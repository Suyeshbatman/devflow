package com.devflow.marketplace.graphql;

import com.devflow.marketplace.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public class GraphQlPaging {
    // [CONSTANT]
    private static final int MAX_PAGE_SIZE = 100;
    // [CONSTRUCTOR] private: nobody can create an object of this class (it only has static methods).
    private GraphQlPaging(){
    }

    // [STATIC METHOD] Turn GraphQL page/size arguments into a safe Pageable, newest first.
    //   The YAML max-page-size setting only applies to REST's ?size=, so GraphQL needs its own cap.
    static PageRequest newestFirst(int page, int size){
        // [STATIC METHOD CALL] Math.max / Math.min clamp the values: page ≥ 0, and size between 1 and 100.
        //   Without this, page = -1 would make PageRequest throw an exception.
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        // [STATIC METHOD CALL] PageRequest.of(...) + [STATIC METHOD CALL] Sort.by(direction, property)
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
