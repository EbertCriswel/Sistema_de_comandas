module com.comandas {
    requires javafx.controls;
    requires javafx.graphics;
    requires com.fasterxml.jackson.databind;

    exports com.comandas.ui to javafx.graphics;
    opens com.comandas.repository to com.fasterxml.jackson.databind;
}
