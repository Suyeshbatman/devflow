package com.devflow.marketplace.graphql;

import com.devflow.marketplace.exception.ForbiddenOperationException;
import com.devflow.marketplace.exception.InvalidOrderException;
import com.devflow.marketplace.exception.OrderNotFoundException;
import com.devflow.marketplace.exception.ProductNotFoundException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolationException;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

// [ANNOTATION] A bean. Spring for GraphQL finds every exception resolver bean automatically.
@Component
// [CLASS] "extends" = INHERITANCE: we get the parent class's behaviour and override one method.
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter{
    // [ANNOTATION] @Override: we're replacing the parent's version of this METHOD.
    @Override
    // [METHOD] Called when a resolver throws. Return an error to handle it, or null for "not mine,
    //   ask the next resolver" (Spring Security has its own resolver for 401/403-style errors).
    //   "protected" = visible to this class, its package, and its subclasses.
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env){
        // [LOCAL VARIABLE] Which classification? "instanceof" checks an object's CLASS at runtime.
        ErrorType type;
        if (ex instanceof ProductNotFoundException || ex instanceof OrderNotFoundException) {
            type = ErrorType.NOT_FOUND;
        } else if (ex instanceof InvalidOrderException || ex instanceof ConstraintViolationException) {
            type = ErrorType.BAD_REQUEST;
        } else if (ex instanceof ForbiddenOperationException) {
            type = ErrorType.FORBIDDEN;
        } else {
            // [KEYWORD] return null: unknown exceptions fall through to Spring's default
            //   (INTERNAL_ERROR, with no internal details exposed).
            return null;
        }

        // [STATIC METHOD CALL] newError(env) fills in the path/location of the failing field;
        //   [METHOD CALL] .errorType(...), .message(...), .build() finish the error OBJECT.
        return GraphqlErrorBuilder.newError(env)
                .errorType(type)
                .message(ex.getMessage())
                .build();
    }
}
