# 🛒 Tradeprint product Service

## 📖 Overview
Tradeprint Product is a scalable and customizable microservices that handles Product functionalities. 
It Provide endpoints to get categories , prices and other info for Product and also handles Indexing of Products.

## ✨ Features
- ➕ **Add/Remove Index:** Easily add or remove products to/from Index Service(Algolia).
- 🛠️ **Price-Grid:** Provide Price-Grid for a particular Product.
- 📡 **API Integration:** Fully documented RESTFul API endpoints for easy integration.
- ⚙️ **Customization:** Easy to extend for additional product operations.

If you're looking for detailed capabilities, please refer to this [document]().

## 🔧 Prerequisites
To build and run Product Service locally, ensure that you have the following prerequisites installed:

### ☕ Java
- **Version:** 17  
  Make sure Java 17 is installed and properly configured in your environment.

### 🛠️ Gradle
- **Version:** 8.0 or higher  
  Ensure Gradle 8 is installed.

### 🖥️ AWS CLI:
- Make sure **AWS CLI** is installed, Refer to [this](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html).

### ✅ Stskeygen
- Refer this [document](https://cimpress-support.atlassian.net/wiki/spaces/CloudKB/pages/15078916313/stskeygen) to install stskeygen, helps you to fetch necessary application credentials

### 🖥️ IDE Setup
- **IntelliJ IDEA** (recommended)
    - Install the latest version from [here](https://www.jetbrains.com/idea/download/).
    - Ensure proper setup of Java 17 and Gradle 8 in your project settings.

## 🚀 Steps to Setup Locally
**Step 1:** Clone the repository to your local machine:
```bash
git clone https://gitlab.com/Tradeprint/replatform/services/product-service.git
cd product-service
```
**Step 2:** Create gradle.properties file at ~/.gradle/ (user home directory) with following details
```bash
artifactoryUser=<Username> <-- Replace with jfrog username
artifactoryPassword=<Reference Token> <-- Replace with jfrog token
```

**Step 3**: Refresh your security token with the below-mentioned command if you're setting up your server for the very first time or after a long time.
```bash
stskeygen -a aws-tradeprint --admin --duration 43200
```

**Step 4:**
- Start your Server locally.
- Go to `http://localhost:8080/swagger-ui.html` to access endpoints.

Once all the mentioned steps are done, start your server by default it will be running on `http://localhost:8080/{apiPaths}` or `http://localhost:8080/swagger-ui.html` to see all API paths.

## 🔨 Build the Project

To build the project, run the following command:

```bash
./gradlew clean build
```

## 📄 API Documentation

The Product-Service provides a detailed API with various endpoints to interact with the Product. The API documentation is powered by OpenAPI 3.0, and you can explore the API after running the service:

**Swagger UI:**  
Navigate to `http://localhost:8080/swagger-ui.html` to interact with the API documentation.

## 🤝 Contributing

- **Create a branch**  
  Checkout a new branch from `main` using the JIRA ticket ID as the branch name.

- **Implement changes**  
  Perform the required code changes or updates in the codebase.

- **Raise a Merge Request (MR)**  
  Submit an MR and assign reviewers or code owners for approval.

- **Address feedback**  
  Respond to any comments or feedback from the code review.

- **Merge changes**  
  Once approved, merge the branch into `main`.
