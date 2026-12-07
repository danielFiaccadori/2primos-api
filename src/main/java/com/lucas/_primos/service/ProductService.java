package com.lucas._primos.service;

import com.lucas._primos.domain.Product;
import com.lucas._primos.dto.ProductRequest;
import com.lucas._primos.dto.ProductResponse;
import com.lucas._primos.exception.BusinessException;
import com.lucas._primos.exception.ResourceNotFoundException;
import com.lucas._primos.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll(Boolean availableOnly) {
        List<Product> products = Boolean.TRUE.equals(availableOnly)
                ? productRepository.findByAvailableTrue()
                : productRepository.findAll();
        return products.stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductResponse.from(getEntityById(id));
    }

    @Transactional(readOnly = true)
    public Product getEntityById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String normalizedName = request.name().trim();
        if (productRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new BusinessException("Já existe um produto cadastrado com o nome: " + normalizedName);
        }

        Product product = new Product();
        product.setName(normalizedName);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl());
        product.setAvailable(request.available() == null || request.available());

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getEntityById(id);
        String normalizedName = request.name().trim();

        if (productRepository.existsByNameIgnoreCaseAndIdNot(normalizedName, id)) {
            throw new BusinessException("Já existe outro produto cadastrado com o nome: " + normalizedName);
        }

        product.setName(normalizedName);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl());
        if (request.available() != null) {
            product.setAvailable(request.available());
        }

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateAvailability(Long id, boolean available) {
        Product product = getEntityById(id);
        product.setAvailable(available);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = getEntityById(id);
        productRepository.delete(product);
    }
}
