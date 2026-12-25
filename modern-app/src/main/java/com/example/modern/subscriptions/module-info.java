module com.example.modern.subscriptions {
    requires spring.modulith;
    requires spring.beans;
    requires spring.context;
    requires spring.data.jpa;
    requires spring.web;
    requires lombok;

    requires com.example.modern.catalog;

    exports com.example.modern.subscriptions.api;
    exports com.example.modern.subscriptions.events;

    // Internal packages - not exported
    // com.example.modern.subscriptions.domain
    // com.example.modern.subscriptions.repository
    // com.example.modern.subscriptions.service
}