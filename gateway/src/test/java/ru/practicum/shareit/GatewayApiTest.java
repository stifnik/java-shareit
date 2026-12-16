package ru.practicum.shareit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.web.client.RestTemplateAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.client.RestTemplate;
import ru.practicum.shareit.booking.BookingClient;
import ru.practicum.shareit.client.ShareItClientConfig;
import ru.practicum.shareit.item.ItemClient;
import ru.practicum.shareit.request.ItemRequestClient;
import ru.practicum.shareit.user.UserClient;

import java.net.ConnectException;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ru.practicum.shareit.client.BaseClient.USER_ID_HEADER;

@WebMvcTest(properties = "shareit-server.url=http://shareit.test:9090")
@ImportAutoConfiguration(RestTemplateAutoConfiguration.class)
@Import({ShareItClientConfig.class, BookingClient.class, ItemClient.class, ItemRequestClient.class, UserClient.class})
class GatewayApiTest {
    private static final String SERVER_URL = "http://shareit.test:9090";
    private static final String USER_ID = "5";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RestTemplate restTemplate;
    private MockRestServiceServer upstream;

    @BeforeEach
    void setUp() {
        upstream = MockRestServiceServer.createServer(restTemplate);
    }

    @AfterEach
    void verifyUpstream() {
        upstream.verify();
    }

    @Test
    void createsRequest() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/requests")).andExpect(method(HttpMethod.POST))
                .andExpect(header(USER_ID_HEADER, USER_ID)).andExpect(content().json("{\"description\":\"Need a drill\"}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":12,\"items\":[]}"));

        mvc.perform(asUser(post("/requests")).contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Need a drill\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12));
    }

    @Test
    void listsOwnRequests() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/requests")).andExpect(method(HttpMethod.GET))
                .andExpect(header(USER_ID_HEADER, USER_ID)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(get("/requests"))).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void listsOtherRequests() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/requests/all")).andExpect(method(HttpMethod.GET))
                .andExpect(header(USER_ID_HEADER, USER_ID))
                .andRespond(withSuccess("[{\"id\":12}]", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(get("/requests/all"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(12));
    }

    @Test
    void getsRequest() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/requests/12")).andExpect(method(HttpMethod.GET))
                .andExpect(header(USER_ID_HEADER, USER_ID))
                .andRespond(withSuccess("{\"id\":12,\"items\":[]}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(get("/requests/12"))).andExpect(status().isOk()).andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void returnsMissingRequestError() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/requests/999")).andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Item request 999 was not found\"}"));

        mvc.perform(asUser(get("/requests/999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Item request 999 was not found"));
    }

    @Test
    void createsItemForRequest() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/items")).andExpect(method(HttpMethod.POST))
                .andExpect(header(USER_ID_HEADER, USER_ID))
                .andExpect(content().json("{\"name\":\"Drill\",\"description\":\"Cordless\",\"available\":true,\"requestId\":12}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":8,\"requestId\":12}"));

        mvc.perform(asUser(post("/items")).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drill\",\"description\":\"Cordless\",\"available\":true,\"requestId\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value(12));
    }

    @Test
    void createsItemWithoutRequest() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/items")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"name\":\"Saw\",\"description\":\"Hand saw\",\"available\":false,\"requestId\":null}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"id\":9}"));

        mvc.perform(asUser(post("/items")).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Saw\",\"description\":\"Hand saw\",\"available\":false}"))
                .andExpect(status().isCreated());
    }

    @Test
    void updatesItem() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/items/8")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"available\":false}"))
                .andRespond(withSuccess("{\"id\":8}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(patch("/items/8")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void getsItem() throws Exception {
        expectGet("/items/8", "{\"id\":8}");

        mvc.perform(asUser(get("/items/8"))).andExpect(status().isOk());
    }

    @Test
    void listsOwnerItems() throws Exception {
        expectGet("/items", "[{\"id\":8}]");

        mvc.perform(asUser(get("/items"))).andExpect(status().isOk());
    }

    @Test
    void searchesItems() throws Exception {
        expectGet("/items/search?text=10%25%20%2B%20a%26b%2F%3F%23", "[]");

        mvc.perform(asUser(get("/items/search")).param("text", "10% + a&b/?#")).andExpect(status().isOk());
    }

    @Test
    void addsComment() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/items/8/comment")).andExpect(method(HttpMethod.POST))
                .andExpect(header(USER_ID_HEADER, USER_ID)).andExpect(content().json("{\"text\":\"Thanks\"}"))
                .andRespond(withSuccess("{\"id\":4}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(post("/items/8/comment")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Thanks\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void createsBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3).withSecond(15).withNano(0);
        String payload = "{\"itemId\":8,\"start\":\"%s\",\"end\":\"%s\"}".formatted(start, start.plusHours(1));
        upstream.expect(requestTo(SERVER_URL + "/bookings")).andExpect(method(HttpMethod.POST))
                .andExpect(header(USER_ID_HEADER, USER_ID)).andExpect(content().json(payload, true))
                .andRespond(withSuccess("{\"id\":31,\"status\":\"WAITING\"}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void approvesBooking() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/bookings/31?approved=true")).andExpect(method(HttpMethod.PATCH))
                .andExpect(header(USER_ID_HEADER, USER_ID))
                .andRespond(withSuccess("{\"id\":31,\"status\":\"APPROVED\"}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(patch("/bookings/31")).param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void getsBooking() throws Exception {
        expectGet("/bookings/31", "{\"id\":31}");

        mvc.perform(asUser(get("/bookings/31"))).andExpect(status().isOk());
    }

    @Test
    void listsBookings() throws Exception {
        expectGet("/bookings?state=ALL", "[]");

        mvc.perform(asUser(get("/bookings"))).andExpect(status().isOk());
    }

    @Test
    void listsOwnerBookings() throws Exception {
        expectGet("/bookings/owner?state=WAITING", "[]");

        mvc.perform(asUser(get("/bookings/owner")).param("state", "WAITING")).andExpect(status().isOk());
    }

    @Test
    void createsUser() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"name\":\"Ada\",\"email\":\"ada@example.com\"}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"id\":5}"));

        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ada\",\"email\":\"ada@example.com\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void updatesUser() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users/5")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"name\":\"Ada L\"}"))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        mvc.perform(patch("/users/5").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada L\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void getsUser() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users/5")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        mvc.perform(get("/users/5")).andExpect(status().isOk());
    }

    @Test
    void listsUsers() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"id\":5}]", MediaType.APPLICATION_JSON));

        mvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    void deletesUser() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users/5")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        mvc.perform(delete("/users/5")).andExpect(status().isNoContent());
    }

    @Test
    void rejectsBlankRequest() throws Exception {
        mvc.perform(asUser(post("/requests")).contentType(MediaType.APPLICATION_JSON).content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("description")));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(asUser(post("/requests")).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request body"));
    }

    @Test
    void requiresUserHeader() throws Exception {
        mvc.perform(get("/requests")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMalformedId() throws Exception {
        mvc.perform(asUser(get("/requests/not-a-number"))).andExpect(status().isBadRequest());
    }

    @Test
    void requiresAvailability() throws Exception {
        mvc.perform(asUser(post("/items")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Drill\",\"description\":\"Cordless\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("available")));
    }

    @Test
    void rejectsZeroRequestId() throws Exception {
        mvc.perform(asUser(post("/items")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Drill\",\"description\":\"Cordless\",\"available\":true,\"requestId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("requestId")));
    }

    @Test
    void rejectsBlankComment() throws Exception {
        mvc.perform(asUser(post("/items/8/comment")).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsBlankItemNameOnUpdate() throws Exception {
        mvc.perform(asUser(patch("/items/8")).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesItemWithMultilineDescription() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/items/8")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"name\":\"Drill\",\"description\":\"Cordless\\nWith battery\"}"))
                .andRespond(withSuccess("{\"id\":8}", MediaType.APPLICATION_JSON));

        mvc.perform(asUser(patch("/items/8")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Drill\",\"description\":\"Cordless\\nWith battery\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsBlankDescriptionOnUpdate() throws Exception {
        mvc.perform(asUser(patch("/items/8")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("description")));
    }

    @Test
    void rejectsBlankUserNameOnUpdate() throws Exception {
        mvc.perform(patch("/users/5").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("name")));
    }

    @Test
    void updatesEmailWithoutName() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users/5")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"email\":\"new@example.com\"}"))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        mvc.perform(patch("/users/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void requiresEmail() throws Exception {
        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidEmailOnUpdate() throws Exception {
        mvc.perform(patch("/users/5").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsEmptyEmailOnUpdate() throws Exception {
        mvc.perform(patch("/users/5").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("email")));
    }

    @Test
    void rejectsReversedBookingDates() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":8,\"start\":\"%s\",\"end\":\"%s\"}".formatted(start, start.minusHours(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Booking must end after it starts")));
    }

    @Test
    void rejectsPastBookingStart() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":8,\"start\":\"2000-01-01T00:00:00\",\"end\":\"%s\"}".formatted(start)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresBookingDates() throws Exception {
        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":8,\"start\":null,\"end\":null}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsUnknownState() throws Exception {
        mvc.perform(asUser(get("/bookings")).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown state: UNKNOWN"));
    }

    @Test
    void rejectsInvalidApproval() throws Exception {
        mvc.perform(asUser(patch("/bookings/31")).param("approved", "invalid")).andExpect(status().isBadRequest());
    }

    @Test
    void returnsBadGatewayWhenShareItServerCannotBeReached() throws Exception {
        upstream.expect(requestTo(SERVER_URL + "/users")).andRespond(withException(new ConnectException()));

        mvc.perform(get("/users"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("ShareIt server is unavailable"));
    }

    @Test
    void rejectsNonPositiveUserId() throws Exception {
        mvc.perform(get("/requests").header(USER_ID_HEADER, 0))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNegativeRequestId() throws Exception {
        mvc.perform(asUser(get("/requests/-1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNonPositiveBookingItemId() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":0,\"start\":\"%s\",\"end\":\"%s\"}".formatted(start, start.plusHours(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("itemId")));
    }

    private void expectGet(String path, String body) {
        upstream.expect(requestTo(SERVER_URL + path)).andExpect(method(HttpMethod.GET))
                .andExpect(header(USER_ID_HEADER, USER_ID)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    private MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder request) {
        return request.header(USER_ID_HEADER, USER_ID);
    }
}
