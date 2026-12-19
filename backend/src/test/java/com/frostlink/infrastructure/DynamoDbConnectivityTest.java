package com.frostlink.infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.TableDescription;
import software.amazon.awssdk.services.dynamodb.model.TableStatus;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "FROSTLINK_AWS_TESTS",
        matches = "true"
)
class DynamoDbConnectivityTest {

    private static final String TABLE_NAME =
            "FrostLinkTimetables";

    @Test
    void shouldConnectToDynamoDbAndVerifyTimetableSchema() {

        try (
            ProfileCredentialsProvider credentials =
                    ProfileCredentialsProvider.create("frostlink");

            DynamoDbClient client = DynamoDbClient.builder()
                    .region(Region.AP_SOUTHEAST_2)
                    .credentialsProvider(credentials)
                    .build()
        ) {

            DescribeTableResponse response =
                    client.describeTable(request ->
                            request.tableName(TABLE_NAME)
                    );

            TableDescription table = response.table();

            assertNotNull(table);

            assertEquals(
                    TABLE_NAME,
                    table.tableName()
            );

            assertEquals(
                    TableStatus.ACTIVE,
                    table.tableStatus()
            );

            assertEquals(
                    1,
                    table.keySchema().size()
            );

            assertEquals(
                    "id",
                    table.keySchema().get(0).attributeName()
            );

            assertEquals(
                    KeyType.HASH,
                    table.keySchema().get(0).keyType()
            );

            assertTrue(
                    table.attributeDefinitions()
                            .stream()
                            .anyMatch(attribute ->
                                    attribute.attributeName().equals("id")
                                    && attribute.attributeType()
                                            == ScalarAttributeType.S
                            )
            );

            System.out.println(
                    "DynamoDB connection successful"
            );

            System.out.println(
                    "Table: " + table.tableName()
            );

            System.out.println(
                    "Status: " + table.tableStatus()
            );

            System.out.println(
                    "Partition key verified successfully"
            );
        }
    }
}