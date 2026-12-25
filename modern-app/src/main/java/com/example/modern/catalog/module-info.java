module com.example.modern.catalog {
    requires spring.modulith;
    requires spring.beans;
    requires spring.context;
    requires spring.data.jpa;
    requires spring.web;
    requires lombok;

    exports com.example.modern.catalog.api;
    exports com.example.modern.catalog.events;

    // Internal packages - not exported
    // com.example.modern.catalog.domain
    // com.example.modern.catalog.repository
    // com.example.modern.catalog.service
}