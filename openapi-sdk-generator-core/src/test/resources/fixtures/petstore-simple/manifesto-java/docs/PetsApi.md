# PetsApi

All URIs are relative to *https://api.petstore.com/v1*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**createPet**](PetsApi.md#createPet) | **POST** /pets | Create a pet |
| [**getPetById**](PetsApi.md#getPetById) | **GET** /pets/{petId} | Get a pet by ID |
| [**listPets**](PetsApi.md#listPets) | **GET** /pets | List all pets |

## createPet

> Pet createPet(pet)

Create a pet

Add a new pet to the store

### Example

```java
org.openapitools.ApiClient apiClient = org.openapitools.ApiClient.create("https://api.petstore.com/v1");
invalidPackageName.PetsApi apiInstance = new invalidPackageName.PetsApi(apiClient);
Pet pet = new Pet(); // Pet | 

try {
    Pet result = apiInstance.createPet(pet);
    System.out.println(result);
} catch (IOException | InterruptedException e) {
    System.err.println("Exception: " + e.getMessage());
    e.printStackTrace();
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|

| **pet** | [**Pet**](Pet.md)|  | |

### Return type

[**Pet**](Pet.md)

## getPetById

> Pet getPetById(petId)

Get a pet by ID

Retrieve a specific pet by its ID

### Example

```java
org.openapitools.ApiClient apiClient = org.openapitools.ApiClient.create("https://api.petstore.com/v1");
invalidPackageName.PetsApi apiInstance = new invalidPackageName.PetsApi(apiClient);
Long petId = 56L; // Long | ID of the pet to retrieve

try {
    Pet result = apiInstance.getPetById(petId);
    System.out.println(result);
} catch (IOException | InterruptedException e) {
    System.err.println("Exception: " + e.getMessage());
    e.printStackTrace();
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|

| **petId** | **Long**| ID of the pet to retrieve | |

### Return type

[**Pet**](Pet.md)

## listPets

> List<Pet> listPets(limit)

List all pets

Retrieve a list of all pets in the store

### Example

```java
org.openapitools.ApiClient apiClient = org.openapitools.ApiClient.create("https://api.petstore.com/v1");
invalidPackageName.PetsApi apiInstance = new invalidPackageName.PetsApi(apiClient);
Integer limit = 20; // Integer | Maximum number of pets to return

try {
    List<Pet> result = apiInstance.listPets(limit);
    System.out.println(result);
} catch (IOException | InterruptedException e) {
    System.err.println("Exception: " + e.getMessage());
    e.printStackTrace();
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|

| **limit** | **Integer**| Maximum number of pets to return | [optional] [default to 20] |

### Return type

[**List<Pet>**](Pet.md)

