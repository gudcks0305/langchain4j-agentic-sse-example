package com.example.agentic.tool;

import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@Component
public class SchemaInfoTool {

    private final DataSource dataSource;

    public SchemaInfoTool(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Tool("Get database schema information (tables and columns)")
    public String getSchemaInfo() {
        StringBuilder schema = new StringBuilder();
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
            
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                schema.append("Table: ").append(tableName).append("\n");
                
                ResultSet columns = metaData.getColumns(null, null, tableName, "%");
                while (columns.next()) {
                    String colName = columns.getString("COLUMN_NAME");
                    String typeName = columns.getString("TYPE_NAME");
                    schema.append("  - ").append(colName).append(" (").append(typeName).append(")\n");
                }
                schema.append("\n");
            }
        } catch (Exception e) {
            return "Error retrieving schema: " + e.getMessage();
        }
        return schema.toString();
    }
}
