package com.devflow.analytics.messaging;

// [CLASS] The topic names this service uses. They're duplicated from the marketplace on purpose:
//   services share CONTRACTS (topic names, JSON shapes), not code.
public final class Topics {
    // [CONSTANT] The topic we CONSUME (owned and created by the marketplace).
    public static final String ORDER_PLACED = "marketplace.order-placed";
    // [CONSTANT] Our dead-letter topic: messages we gave up on. ".DLT" is a common convention.
    public static final String ORDER_PLACED_DLT = "marketplace.order-placed.DLT";
    //CONSTRUCTOR
    private Topics(){

    }
}
