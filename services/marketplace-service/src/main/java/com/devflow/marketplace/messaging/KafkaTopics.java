package com.devflow.marketplace.messaging;

// [CLASS] Topic names in ONE place. A typo in a topic name silently sends events nowhere useful,
//   so a constant is much safer than repeating the string.
public final class KafkaTopics {
    // [CONSTANT] Naming convention: <owning service>.<event-name>
    public static final String ORDER_PLACED = "marketplace.order-placed";
    // [CONSTRUCTOR] private: a constants holder, never instantiated.
    private KafkaTopics(){

    }
}
