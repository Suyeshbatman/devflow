package com.devflow.marketplace.graphql;

import com.devflow.marketplace.dto.PageResponse;
import com.devflow.marketplace.dto.ProductResponse;
import com.devflow.marketplace.entity.ProductCategory;
import com.devflow.marketplace.service.ProductService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import java.util.UUID;

@Controller
// [CLASS] Resolvers for product queries. They're public (the URL is open, and there's no @PreAuthorize).
public class ProductGraphQlController {
    // [FIELD] The SAME service the REST controller uses. No business logic is duplicated.
    private final ProductService productService;

    public ProductGraphQlController(ProductService productService){
        this.productService = productService;
    }
    // [ANNOTATION] Resolves "Query.products" (the method name matches the schema field name).
    @QueryMapping
    // [METHOD] [PARAMETER]s come from the GraphQL arguments with the same names.
    //   category is null when it's omitted. page/size get the schema defaults (0 and 20) when omitted.
    public PageResponse<ProductResponse> products(
            @Argument ProductCategory category,
            @Argument int page,
            @Argument int size
    ){
        // [STATIC METHOD CALL] Build a safe Pageable, then reuse the REST logic.
        return productService.list(category, GraphQlPaging.newestFirst(page, size));
    }
    // [ANNOTATION] Resolves "Query.product".
    @QueryMapping
    // [METHOD] The ID arrives as text; Spring converts it to a UUID.
    //   Not found → ProductNotFoundException → our resolver → a NOT_FOUND error.
    public ProductResponse product(@Argument UUID id){
        return productService.getById(id);
    }
}
