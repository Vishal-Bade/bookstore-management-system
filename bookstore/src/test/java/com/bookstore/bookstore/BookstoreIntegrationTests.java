package com.bookstore.bookstore;

import com.bookstore.bookstore.dto.LoginRequest;
import com.bookstore.bookstore.dto.LoginResponse;
import com.bookstore.bookstore.entity.Book;
import com.bookstore.bookstore.entity.Order;
import com.bookstore.bookstore.entity.OrderItem;
import com.bookstore.bookstore.entity.User;
import com.bookstore.bookstore.enums.Role;
import com.bookstore.bookstore.repository.BookRepository;
import com.bookstore.bookstore.repository.OrderRepository;
import com.bookstore.bookstore.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
public class BookstoreIntegrationTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private OrderRepository orderRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        orderRepository.deleteAll();
        userRepository.deleteAll();
        bookRepository.deleteAll();
    }

    @Test
    public void testFullWorkflow() throws Exception {
        // 1. Register Admin and Customer
        User admin = new User(null, "Admin User", "admin@bookstore.com", "adminpass", Role.ADMIN, null);
        mockMvc.perform(post("/api/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string("User Registered Successfully"));

        User customer = new User(null, "Customer User", "customer@bookstore.com", "customerpass", Role.CUSTOMER, null);
        mockMvc.perform(post("/api/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customer)))
                .andExpect(status().isOk());

        // 2. Login Admin & Customer to retrieve tokens
        LoginRequest adminLogin = new LoginRequest();
        adminLogin.setEmail("admin@bookstore.com");
        adminLogin.setPassword("adminpass");

        MvcResult adminLoginResult = mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse adminResponse = objectMapper.readValue(
                adminLoginResult.getResponse().getContentAsString(), LoginResponse.class);
        String adminToken = "Bearer " + adminResponse.getToken();

        LoginRequest customerLogin = new LoginRequest();
        customerLogin.setEmail("customer@bookstore.com");
        customerLogin.setPassword("customerpass");

        MvcResult customerLoginResult = mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse customerResponse = objectMapper.readValue(
                customerLoginResult.getResponse().getContentAsString(), LoginResponse.class);
        String customerToken = "Bearer " + customerResponse.getToken();

        // 3. Admin adds a Book
        Book book = new Book(null, "Clean Code", "Robert C. Martin", "Programming", "978-0132350884", 45.0, "A handbook of agile software craftsmanship", 10, "http://example.com/cleancode.jpg");
        MvcResult bookResult = mockMvc.perform(post("/api/books")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(book)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andReturn();

        Book savedBook = objectMapper.readValue(bookResult.getResponse().getContentAsString(), Book.class);

        // 4. Test unauthorized book adding by customer
        mockMvc.perform(post("/api/books")
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(book)))
                .andExpect(status().isForbidden());

        // 5. Test search and pagination
        mockMvc.perform(get("/api/books/search?query=Robert")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));

        mockMvc.perform(get("/api/books/page?page=0&size=5")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Clean Code"));

        // 6. Customer places an Order
        Order order = new Order();
        OrderItem item = new OrderItem(null, 2, null, savedBook, null);
        order.setItems(List.of(item));

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.totalPrice").value(90.0))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        Order savedOrder = objectMapper.readValue(orderResult.getResponse().getContentAsString(), Order.class);

        // Verify stock quantity decreased from 10 to 8
        Book updatedBook = bookRepository.findById(savedBook.getId()).orElseThrow();
        assertThat(updatedBook.getStockQuantity()).isEqualTo(8);

        // 7. Order history retrieval for Customer
        mockMvc.perform(get("/api/orders/my-orders")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(savedOrder.getId()));

        // 8. Test error handling - insufficient stock
        Order orderFail = new Order();
        OrderItem itemFail = new OrderItem(null, 15, null, savedBook, null);
        orderFail.setItems(List.of(itemFail));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderFail)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient stock")));
    }
}
