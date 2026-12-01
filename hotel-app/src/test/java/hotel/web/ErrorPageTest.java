package hotel.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hotel.app.HotelApplication;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Browser errors show error.html, the REST API keeps JSON errors.
 * MockMvc has no Tomcat that forwards a failed request to /error, so the first tests only check the status
 * and the last tests call /error directly with the status code set as a request attribute, like Tomcat does.
 */
@SpringBootTest(classes = HotelApplication.class)
class ErrorPageTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    // --- Status of the original request ---

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void unknownPageGives404() throws Exception {
        mvc.perform(get("/does-not-exist").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void customerOnAdminPageGets403() throws Exception {
        mvc.perform(get("/admin").accept(MediaType.TEXT_HTML))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void unknownRoomInApiGives404() throws Exception {
        mvc.perform(get("/api/rooms/999").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    // --- Content of /error, as Tomcat would forward to it ---

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void errorPageFor404ShowsOwnText() throws Exception {
        mvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
                        .accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("This page does not exist")))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void errorPageFor403ShowsOwnText() throws Exception {
        mvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403)
                        .accept(MediaType.TEXT_HTML))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("You are not allowed")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void errorForJsonClientIsJsonNotHtml() throws Exception {
        mvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(not(containsString("<html"))));
    }
}
