package com.mock.extensions;

import com.fasterxml.jackson.databind.*;
import com.github.tomakehurst.wiremock.extension.ResponseTransformer;
import com.github.tomakehurst.wiremock.http.*;
import com.github.tomakehurst.wiremock.common.FileSource;
import com.github.tomakehurst.wiremock.extension.Parameters;

import java.util.*;


public class GraphQLFieldAwareTransformer extends ResponseTransformer {

    private static final ObjectMapper mapper = new ObjectMapper();

    // Our full backend object (10 fields) 
    // (we can retrieve from wiremock rest api)
    private static final Map<String, Object> FULL_USER = Map.of(
            "id", "1",
            "name", "Alice",
            "email", "alice@test.com",
            "phone", "9999999999",
            "address", "Delhi",
            "role", "ADMIN",
            "status", "ACTIVE",
            "createdAt", "2024-01-01",
            "updatedAt", "2024-06-01",
            "profilePic", "https://img.test.com/a.png"
    );

    // Transform the response based on requested fields (logic for handle "user" query only )
    @Override
    public Response transform(Request request, Response response, FileSource files, Parameters parameters) {
        try {
            String body = request.getBodyAsString(); // Get request body
            JsonNode root = mapper.readTree(body); // Parse JSON
            String query = root.get("query").asText(); // Extract query string

            Set<String> requestedFields = extractFields(query); // Extract requested fields

            Map<String, Object> filteredUser = new HashMap<>(); // Prepare filtered user data
            for (String field : requestedFields) {
                if (FULL_USER.containsKey(field)) {
                    filteredUser.put(field, FULL_USER.get(field));
                }
            }

            Map<String, Object> data = Map.of("user", filteredUser); // Prepare final data map
            String responseJson = mapper.writeValueAsString(Map.of("data", data)); // Convert to JSON

            return Response.Builder.like(response)
                    .but()
                    .body(responseJson)
                    .build();

        } catch (Exception e) {
            return Response.Builder.like(response)
                    .but()
                    .status(500)
                    .body("{\"errors\":[{\"message\":\"Server error\"}]}")
                    .build();
        }
    }

    // field extractor that parses the query and extracts requested fields
    private Set<String> extractFields(String query) {
        Set<String> fields = new HashSet<>(); // Extract fields from query

        int start = query.indexOf("{", query.indexOf("user"));
        int end = query.indexOf("}", start);
        String fieldBlock = query.substring(start + 1, end).trim();

        for (String field : fieldBlock.split("\\s+")) {
            if (!field.isBlank()) {
                fields.add(field.replaceAll("[^a-zA-Z]", ""));
            }
        }
        return fields;
    }



    // Name of the transformer used in WireMock config
    @Override
    public String getName() {
        return "graphql-field-aware-transformer";
    }



    // This transformer is applied only when explicitly specified
    @Override
    public boolean applyGlobally() {
        return false;
    }
}


