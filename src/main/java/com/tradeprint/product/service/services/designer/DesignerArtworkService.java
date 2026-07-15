package com.tradeprint.product.service.services.designer;

import com.tradeprint.product.service.clients.retrofit.ProofPdfClient;
import com.tradeprint.product.service.configs.DesignerArtworkProperties;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.designer.ArtworkDetails;
import com.tradeprint.product.service.models.designer.ArtworkDownloadRequest;
import com.tradeprint.product.service.models.designer.ArtworkDownloadResponse;
import com.tradeprint.product.service.models.designer.ArtworkUploadRequest;
import com.tradeprint.product.service.models.designer.ArtworkUploadResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ResponseBody;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import retrofit2.Response;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/**
 * Implements the designer "save my design and resume later" flow.
 *
 * <p>download-artwork ingests the designer proof PDF, stamps a generated artworkId into its
 * metadata, stores the PDF in S3 and the design context in DynamoDB, and returns a short-lived
 * presigned download URL. upload-artwork validates a re-uploaded artwork (age, product, user
 * selections) against that stored context.
 */
@Slf4j
@Service
@AllArgsConstructor
public class DesignerArtworkService {

  private static final String ARTWORK_ID_METADATA_KEY = "artworkId";
  private static final String PDF_LANGUAGE = "en-US";
  private static final String ATTACHMENT_FILENAME_FORMAT = "attachment;filename=design_%s.pdf";

  private static final String ATTR_ARTWORK_ID = "artworkId";
  private static final String ATTR_PRODUCT_ID = "productId";
  private static final String ATTR_PRODUCT_PAGE_URL = "productPageUrl";
  private static final String ATTR_DOC_REF_URL = "docRefUrl";
  private static final String ATTR_PROOF_PDF_URL = "proofPDFURL";
  private static final String ATTR_USER_SELECTION = "userSelection";
  private static final String ATTR_TIMESTAMP = "timestamp";
  private static final String ATTR_TTL = "ttl";

  private final ProofPdfClient proofPdfClient;
  private final S3Client s3Client;
  private final S3Presigner s3Presigner;
  private final DynamoDbClient dynamoDbClient;
  private final DesignerArtworkProperties properties;
  private final Clock clock;

  /**
   * Ingests the proof PDF, stamps it with a generated artworkId, stores it in S3, records the
   * design context in DynamoDB and returns a presigned download URL.
   *
   * @param request the download-artwork request.
   * @return response holding the presigned URL of the stamped PDF.
   */
  public ArtworkDownloadResponse downloadArtwork(ArtworkDownloadRequest request) {
    validateProofPdfUrl(request.getProofPdfUrl());

    Instant now = clock.instant();
    String artworkId = UUID.randomUUID() + "-" + now.getEpochSecond();

    Path rawPdf = null;
    Path stampedPdf = null;
    try {
      rawPdf = fetchProofPdf(request.getProofPdfUrl());
      stampedPdf = stampArtworkId(rawPdf, artworkId);

      String objectKey = buildObjectKey(artworkId, now);
      s3Client.putObject(
          PutObjectRequest.builder()
              .bucket(properties.getBucket())
              .key(objectKey)
              .contentType("application/pdf")
              .build(),
          RequestBody.fromFile(stampedPdf));

      String artworkUrl = presignDownloadUrl(objectKey, artworkId);
      saveArtworkRecord(request, artworkId, now);

      log.info(
          "Stored designer artwork {} at s3://{}/{}", artworkId, properties.getBucket(), objectKey);
      return new ArtworkDownloadResponse(artworkUrl, true);
    } finally {
      deleteQuietly(rawPdf);
      deleteQuietly(stampedPdf);
    }
  }

  /**
   * Validates a re-uploaded artwork against the stored design context: the record must exist, be
   * within the expiry window and match both the product and the user selections.
   *
   * @param request the upload-artwork request.
   * @return legacy-compatible response envelope whose status field is also the HTTP status.
   */
  public ArtworkUploadResponse uploadArtwork(ArtworkUploadRequest request) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(properties.getDynamoTable())
                    .key(
                        Map.of(
                            ATTR_ARTWORK_ID,
                            AttributeValue.builder().s(request.getArtworkId()).build()))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return failure(404, "ARTWORK_NOT_FOUND", "Artwork not found", null);
    }

    if (isExpired(item, request.getArtworkId())) {
      return failure(400, "ARTWORK_EXPIRED", "Artwork expired", null);
    }

    String productPageUrl = stringAttribute(item, ATTR_PRODUCT_PAGE_URL);
    if (!request.getProductId().equalsIgnoreCase(stringAttribute(item, ATTR_PRODUCT_ID))) {
      return failure(409, "PRODUCT_MISMATCH", "ProductId mismatch", productPageUrl);
    }

    Map<String, String> storedSelection = userSelectionAttribute(item);
    if (!storedSelection.equals(request.getUserSelection())) {
      return failure(409, "SELECTION_MISMATCH", "UserSelection mismatch", productPageUrl);
    }

    ArtworkDetails details =
        ArtworkDetails.builder()
            .artworkId(stringAttribute(item, ATTR_ARTWORK_ID))
            .productId(stringAttribute(item, ATTR_PRODUCT_ID))
            .productPageUrl(productPageUrl)
            .docRefUrl(stringAttribute(item, ATTR_DOC_REF_URL))
            .proofPdfUrl(stringAttribute(item, ATTR_PROOF_PDF_URL))
            .userSelection(storedSelection)
            .build();
    return ArtworkUploadResponse.builder()
        .artworkDetails(details)
        .success(true)
        .status(200)
        .build();
  }

  /**
   * Rejects proof URLs that are not https or whose host is not on the configured allowlist. With an
   * empty allowlist any https host is accepted (logged) to ease cutover.
   */
  private void validateProofPdfUrl(String proofPdfUrl) {
    URI uri;
    try {
      uri = URI.create(proofPdfUrl);
    } catch (IllegalArgumentException e) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "proofPDFURL is not a valid URL: " + proofPdfUrl);
    }
    if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "proofPDFURL must be an absolute https URL");
    }
    if (properties.getAllowedProofHosts().isEmpty()) {
      log.warn(
          "No designer proof host allowlist configured; accepting proofPDFURL host {}",
          uri.getHost());
      return;
    }
    boolean allowed =
        properties.getAllowedProofHosts().stream()
            .anyMatch(host -> host.equalsIgnoreCase(uri.getHost()));
    if (!allowed) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY,
          "proofPDFURL host '" + uri.getHost() + "' is not an allowed proof PDF source");
    }
  }

  /**
   * Streams the proof PDF to a temp file. The caller is responsible for deleting the returned file.
   *
   */
  private Path fetchProofPdf(String proofPdfUrl) {
    try {
      Path target = Files.createTempFile("designer-proof-", ".pdf");
      Response<ResponseBody> response = proofPdfClient.fetchProofPdf(proofPdfUrl).execute();
      if (!response.isSuccessful() || response.body() == null) {
        throw new BusinessException(
            ErrorCode.BAD_GATEWAY, "Failed to fetch proof PDF: HTTP " + response.code());
      }
      try (ResponseBody body = response.body();
          InputStream in = body.byteStream();
          OutputStream out = Files.newOutputStream(target)) {
        in.transferTo(out);
      }
      return target;
    } catch (IOException e) {
      throw new BusinessException(
          ErrorCode.BAD_GATEWAY, "Failed to fetch proof PDF: " + e.getMessage());
    }
  }

  /**
   * Loads the PDF, strips any encryption/permissions so it can be modified and later re-read, and
   * stamps the artworkId into the custom metadata the upload flow reads back client-side.
   */
  private Path stampArtworkId(Path rawPdf, String artworkId) {
    try {
      Path stamped = Files.createTempFile("designer-artwork-", ".pdf");
      try (PDDocument document = Loader.loadPDF(rawPdf.toFile())) {
        document.setAllSecurityToBeRemoved(true);
        document
            .getDocumentInformation()
            .setCustomMetadataValue(ARTWORK_ID_METADATA_KEY, artworkId);
        document.getDocumentCatalog().setLanguage(PDF_LANGUAGE);
        document.save(stamped.toFile());
      }
      return stamped;
    } catch (IOException e) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "Unable to process proof PDF: " + e.getMessage());
    }
  }

  private String buildObjectKey(String artworkId, Instant now) {
    return properties.getEnvironment().toLowerCase()
        + "/"
        + LocalDate.ofInstant(now, ZoneOffset.UTC)
        + "/"
        + artworkId;
  }

  private String presignDownloadUrl(String objectKey, String artworkId) {
    GetObjectRequest getObjectRequest =
        GetObjectRequest.builder()
            .bucket(properties.getBucket())
            .key(objectKey)
            .responseContentDisposition(String.format(ATTACHMENT_FILENAME_FORMAT, artworkId))
            .build();
    return s3Presigner
        .presignGetObject(
            GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(properties.getPresignMinutes()))
                .getObjectRequest(getObjectRequest)
                .build())
        .url()
        .toString();
  }

  /**
   * Persists the artwork record with the same item schema as the legacy module so both services can
   * share the table during cutover. The conditional write guards against key collisions.
   */
  private void saveArtworkRecord(ArtworkDownloadRequest request, String artworkId, Instant now) {
    Map<String, AttributeValue> userSelection =
        request.getUserSelection().entrySet().stream()
            .collect(
                Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> AttributeValue.builder().s(entry.getValue()).build()));

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ATTR_ARTWORK_ID, AttributeValue.builder().s(artworkId).build());
    item.put(ATTR_PRODUCT_ID, AttributeValue.builder().s(request.getProductId()).build());
    item.put(
        ATTR_PRODUCT_PAGE_URL, AttributeValue.builder().s(request.getProductPageUrl()).build());
    item.put(ATTR_DOC_REF_URL, AttributeValue.builder().s(request.getDocRefUrl()).build());
    item.put(ATTR_PROOF_PDF_URL, AttributeValue.builder().s(request.getProofPdfUrl()).build());
    item.put(ATTR_USER_SELECTION, AttributeValue.builder().m(userSelection).build());
    item.put(
        ATTR_TIMESTAMP, AttributeValue.builder().n(Long.toString(now.getEpochSecond())).build());
    item.put(
        ATTR_TTL,
        AttributeValue.builder()
            .n(Long.toString(now.plus(properties.getTtlDays(), ChronoUnit.DAYS).getEpochSecond()))
            .build());

    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(properties.getDynamoTable())
            .item(item)
            .conditionExpression("attribute_not_exists(" + ATTR_ARTWORK_ID + ")")
            .build());
  }

  private boolean isExpired(Map<String, AttributeValue> item, String artworkId) {
    AttributeValue timestamp = item.get(ATTR_TIMESTAMP);
    if (timestamp == null || timestamp.n() == null) {
      throw new BusinessException(
          ErrorCode.SERVER_ERROR, "Artwork record " + artworkId + " has no timestamp attribute");
    }
    LocalDate createdOn =
        LocalDate.ofInstant(Instant.ofEpochSecond(Long.parseLong(timestamp.n())), ZoneOffset.UTC);
    return ChronoUnit.DAYS.between(createdOn, LocalDate.now(clock)) > properties.getExpiryDays();
  }

  private static String stringAttribute(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    return value != null ? value.s() : null;
  }

  private static Map<String, String> userSelectionAttribute(Map<String, AttributeValue> item) {
    AttributeValue value = item.get(ATTR_USER_SELECTION);
    if (value == null || !value.hasM()) {
      return Map.of();
    }
    return value.m().entrySet().stream()
        .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().s()));
  }

  private static ArtworkUploadResponse failure(
      int status, String errorCode, String errorDetails, String productPageUrl) {
    return ArtworkUploadResponse.builder()
        .errorCode(errorCode)
        .errorDetails(errorDetails)
        .productPageUrl(productPageUrl)
        .success(false)
        .status(status)
        .build();
  }

  private static void deleteQuietly(Path file) {
    if (file == null) {
      return;
    }
    try {
      Files.deleteIfExists(file);
    } catch (IOException e) {
      log.warn("Failed to delete temp artwork file {}", file, e);
    }
  }
}
