# DefaultApi

All URIs are relative to *https://api.example.com/v1*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**healthCheck**](DefaultApi.md#healthCheck) | **GET** /health | Health check endpoint |

## healthCheck

> HealthStatus healthCheck()

Health check endpoint

Returns service health status

### Example

```java
org.openapitools.ApiClient apiClient = org.openapitools.ApiClient.create("https://api.example.com/v1");
invalidPackageName.DefaultApi apiInstance = new invalidPackageName.DefaultApi(apiClient);

try {
    HealthStatus result = apiInstance.healthCheck();
    System.out.println(result);
} catch (IOException | InterruptedException e) {
    System.err.println("Exception: " + e.getMessage());
    e.printStackTrace();
}
```

### Parameters
This endpoint does not need any parameter.

### Return type

[**HealthStatus**](HealthStatus.md)

