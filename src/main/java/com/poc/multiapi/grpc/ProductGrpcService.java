package com.poc.multiapi.grpc;

import com.poc.multiapi.dto.ProductRequest;
import com.poc.multiapi.grpc.generated.*;
import com.poc.multiapi.model.Product;
import com.poc.multiapi.service.ProductService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.math.BigDecimal;
import java.util.List;

/**
 * gRPC Service implementation for Product operations.
 * Demonstrates gRPC with Protocol Buffers.
 * 
 * Available RPCs:
 * - GetProduct: Unary call to get a product by ID
 * - CreateProduct: Unary call to create a new product
 * - UpdateProduct: Unary call to update a product
 * - DeleteProduct: Unary call to delete a product
 * - ListProducts: Unary call to get all products
 * - StreamProducts: Server streaming to stream all products
 */
@GrpcService
@RequiredArgsConstructor
@Slf4j
public class ProductGrpcService extends ProductServiceGrpc.ProductServiceImplBase {

    private final ProductService productService;

    /**
     * Get a single product by ID (Unary RPC).
     */
    @Override
    public void getProduct(GetProductRequest request, StreamObserver<com.poc.multiapi.grpc.generated.Product> responseObserver) {
        log.info("gRPC: GetProduct called for ID: {}", request.getId());
        
        productService.getProductEntity(request.getId())
                .ifPresentOrElse(
                        product -> {
                            responseObserver.onNext(toProto(product));
                            responseObserver.onCompleted();
                        },
                        () -> {
                            log.warn("gRPC: Product not found: {}", request.getId());
                            responseObserver.onError(
                                    Status.NOT_FOUND
                                            .withDescription("Product not found with ID: " + request.getId())
                                            .asRuntimeException()
                            );
                        }
                );
    }

    /**
     * Create a new product (Unary RPC).
     */
    @Override
    public void createProduct(CreateProductRequest request, StreamObserver<com.poc.multiapi.grpc.generated.Product> responseObserver) {
        log.info("gRPC: CreateProduct called for: {}", request.getName());
        
        try {
            ProductRequest productRequest = ProductRequest.builder()
                    .name(request.getName())
                    .description(request.getDescription())
                    .price(new BigDecimal(request.getPrice()))
                    .category(request.getCategory())
                    .build();
            
            var created = productService.createProduct(productRequest);
            
            com.poc.multiapi.grpc.generated.Product protoProduct = com.poc.multiapi.grpc.generated.Product.newBuilder()
                    .setId(created.getId())
                    .setName(created.getName())
                    .setDescription(created.getDescription() != null ? created.getDescription() : "")
                    .setPrice(created.getPrice().toString())
                    .setCategory(created.getCategory())
                    .setCreatedAt(created.getCreatedAt().toString())
                    .setUpdatedAt(created.getUpdatedAt().toString())
                    .build();
            
            responseObserver.onNext(protoProduct);
            responseObserver.onCompleted();
            
        } catch (NumberFormatException e) {
            log.error("gRPC: Invalid price format: {}", request.getPrice());
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription("Invalid price format: " + request.getPrice())
                            .asRuntimeException()
            );
        } catch (Exception e) {
            log.error("gRPC: Error creating product", e);
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Error creating product: " + e.getMessage())
                            .asRuntimeException()
            );
        }
    }

    /**
     * Update an existing product (Unary RPC).
     */
    @Override
    public void updateProduct(UpdateProductRequest request, StreamObserver<com.poc.multiapi.grpc.generated.Product> responseObserver) {
        log.info("gRPC: UpdateProduct called for ID: {}", request.getId());
        
        try {
            ProductRequest productRequest = ProductRequest.builder()
                    .name(request.getName())
                    .description(request.getDescription())
                    .price(new BigDecimal(request.getPrice()))
                    .category(request.getCategory())
                    .build();
            
            productService.updateProduct(request.getId(), productRequest)
                    .ifPresentOrElse(
                            updated -> {
                                com.poc.multiapi.grpc.generated.Product protoProduct = com.poc.multiapi.grpc.generated.Product.newBuilder()
                                        .setId(updated.getId())
                                        .setName(updated.getName())
                                        .setDescription(updated.getDescription() != null ? updated.getDescription() : "")
                                        .setPrice(updated.getPrice().toString())
                                        .setCategory(updated.getCategory())
                                        .setCreatedAt(updated.getCreatedAt().toString())
                                        .setUpdatedAt(updated.getUpdatedAt().toString())
                                        .build();
                                
                                responseObserver.onNext(protoProduct);
                                responseObserver.onCompleted();
                            },
                            () -> {
                                log.warn("gRPC: Product not found for update: {}", request.getId());
                                responseObserver.onError(
                                        Status.NOT_FOUND
                                                .withDescription("Product not found with ID: " + request.getId())
                                                .asRuntimeException()
                                );
                            }
                    );
            
        } catch (NumberFormatException e) {
            log.error("gRPC: Invalid price format: {}", request.getPrice());
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription("Invalid price format: " + request.getPrice())
                            .asRuntimeException()
            );
        }
    }

    /**
     * Delete a product (Unary RPC).
     */
    @Override
    public void deleteProduct(DeleteProductRequest request, StreamObserver<DeleteProductResponse> responseObserver) {
        log.info("gRPC: DeleteProduct called for ID: {}", request.getId());
        
        boolean deleted = productService.deleteProduct(request.getId());
        
        DeleteProductResponse response = DeleteProductResponse.newBuilder()
                .setSuccess(deleted)
                .setMessage(deleted ? "Product deleted successfully" : "Product not found")
                .build();
        
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * List all products (Unary RPC returning a list).
     */
    @Override
    public void listProducts(ListProductsRequest request, StreamObserver<ProductListResponse> responseObserver) {
        log.info("gRPC: ListProducts called");
        
        List<Product> products = productService.getAllProductEntities();
        
        ProductListResponse.Builder responseBuilder = ProductListResponse.newBuilder()
                .setTotalCount(products.size());
        
        for (Product product : products) {
            responseBuilder.addProducts(toProto(product));
        }
        
        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    /**
     * Stream all products (Server Streaming RPC).
     * This demonstrates gRPC's streaming capability - products are sent one by one.
     */
    @Override
    public void streamProducts(ListProductsRequest request, StreamObserver<com.poc.multiapi.grpc.generated.Product> responseObserver) {
        log.info("gRPC: StreamProducts called (server streaming)");
        
        List<Product> products = productService.getAllProductEntities();
        
        for (Product product : products) {
            log.debug("gRPC: Streaming product: {}", product.getId());
            responseObserver.onNext(toProto(product));
            
            // Simulate some processing delay for demonstration
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                responseObserver.onError(
                        Status.CANCELLED
                                .withDescription("Stream interrupted")
                                .asRuntimeException()
                );
                return;
            }
        }
        
        log.info("gRPC: Finished streaming {} products", products.size());
        responseObserver.onCompleted();
    }

    /**
     * Convert Product entity to Protocol Buffer message.
     */
    private com.poc.multiapi.grpc.generated.Product toProto(Product product) {
        return com.poc.multiapi.grpc.generated.Product.newBuilder()
                .setId(product.getId())
                .setName(product.getName())
                .setDescription(product.getDescription() != null ? product.getDescription() : "")
                .setPrice(product.getPrice().toString())
                .setCategory(product.getCategory())
                .setCreatedAt(product.getCreatedAt() != null ? product.getCreatedAt().toString() : "")
                .setUpdatedAt(product.getUpdatedAt() != null ? product.getUpdatedAt().toString() : "")
                .build();
    }
}

