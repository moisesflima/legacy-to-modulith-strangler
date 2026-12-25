module com.example.modern.billing {
    requires spring.modulith;
    requires spring.beans;
    requires spring.context;
    requires spring.web;
    requires lombok;

    requires com.example.modern.subscriptions;

    exports com.example.modern.billing.api;
    exports com.example.modern.billing.events;

    // Internal packages - not exported
    // com.example.modern.billing.domain
    // com.example.modern.billing.repository
    // com.example.modern.billing.service
}