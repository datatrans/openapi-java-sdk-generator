package ch.datatrans.model;

import ch.datatrans.invoker.JSON;
import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The API adds response properties and enum values at any time ("API Evolution" in the API reference),
/// so the generated models must accept them instead of failing.
class ApiEvolutionTest {

    @Test
    void whenResponseHasUnknownProperties_thenKnownValuesAreStillRead() {
        StatusResponse response = JSON.getGson().fromJson("{\"transactionId\":\"123\",\"status\":\"settled\","
                + "\"someNewProperty\":{\"nested\":true},"
                + "\"card\":{\"masked\":\"424242xxxxxx4242\",\"someNewCardProperty\":1}}", StatusResponse.class);

        assertEquals("123", response.getTransactionId());
        assertEquals(StatusResponse.StatusEnum.SETTLED, response.getStatus());
        Assertions.assertNotNull(response.getCard());
        assertEquals("424242xxxxxx4242", response.getCard().getMasked());
    }

    @Test
    void whenErrorCodeIsUnknown_thenItMapsToUnknownToSdkVersion() {
        TransactionsError error = JSON.getGson().fromJson(
                "{\"code\":\"SOME_NEW_CODE\",\"message\":\"something went wrong\"}", TransactionsError.class);

        assertEquals(TransactionsErrorCode.UNKNOWN_TO_SDK_VERSION, error.getCode());
        assertEquals("something went wrong", error.getMessage());
    }

    @Test
    void whenTransactionStatusIsUnknown_thenItMapsToUnknownToSdkVersion() {
        StatusResponse response = JSON.getGson().fromJson(
                "{\"transactionId\":\"123\",\"status\":\"some_new_status\"}", StatusResponse.class);

        assertEquals(StatusResponse.StatusEnum.UNKNOWN_TO_SDK_VERSION, response.getStatus());
    }

    @Test
    void whenNestedOneOfHasUnknownProperty_thenDiscriminatorSelectsModel() {
        BulkTokenizeResponse response = JSON.getGson().fromJson("{\"responses\":["
                + "{\"type\":\"CARD\",\"alias\":\"card-alias\",\"someNewProperty\":1},"
                + "{\"type\":\"CVV\",\"alias\":\"cvv-alias\",\"someNewProperty\":2}]}", BulkTokenizeResponse.class);

        Assertions.assertNotNull(response.getResponses());
        CardTokenizeResponse card = (CardTokenizeResponse) response.getResponses().get(0).getActualInstance();
        CvvTokenizeResponse cvv = (CvvTokenizeResponse) response.getResponses().get(1).getActualInstance();
        assertEquals("card-alias", card.getAlias());
        assertEquals("cvv-alias", cvv.getAlias());
    }

    @Test
    void whenDiscriminatorIsNull_thenItFailsAsJsonSyntaxError() {
        // Gson wraps an IOException from read() in JsonSyntaxException, which the SDK handles as a parse error.
        // An unchecked exception from the discriminator lookup would escape that handling.
        Assertions.assertThrows(JsonSyntaxException.class,
                () -> JSON.getGson().fromJson("{\"type\":null}", TokenizeResponse.class));
    }

    @Test
    void whenRequestIsSerialized_thenNoAdditionalPropertiesFieldIsSent() {
        InitRequest request = new InitRequest()
                .currency("CHF")
                .amount(100L)
                .refno("ref-1")
                .paymentMethods(List.of(InitRequest.PaymentMethodsEnum.VIS));

        String json = JSON.serialize(request);

        assertEquals("{\"amount\":100,\"currency\":\"CHF\",\"refno\":\"ref-1\",\"paymentMethods\":[\"VIS\"]}", json);
    }
}
