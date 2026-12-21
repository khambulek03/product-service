# Product Microservice
- A Spring Boot microservice for managing products with Kafka events, Redis caching, and Docker image.

# Tech stack
- Java 21, Spring Boot, Spring Data JPA, MySQL, Kafka, Redis, Docker, GitHub Actions

# Architecture
[Client] -> [ProductAPI] -> [MySQL Database]    
            |-> publishes Product.created/updated/deleted events -> Kafka   
            |-> cache GET /products/** -> Redis 

## How to Run?
docker compose up -d --build    
<u>*runs on http://localhost:8081*</u>

# API Endpoints
- <u>**POST** /api/v1/products</u>
- <u>**GET** /api/v1/products/{productId}</u>
- <u>**GET** /api/v1/products?page=0&size=20&key=&sort=name&dir=asc</u> 
- <u>**GET** /api/v1/products/category?categoryId={id}&page=0&size=20&key=&sort=name&dir=asc</u>
- <u>**PUT** /api/v1/products/{productId}</u>
- <u>**DELETE** /api/v1/products/{productId}</u>

## Kafka Topics
1. product-created
2. product-updated
3. product-deleted

## Caching
- GET /api/v1/products
- GET /api/v1/products/**
- Evicted on POST, PUT & DELETE endpoints to avoid stale reads.
