package com.workshop.workshop_api.controller;

import com.workshop.workshop_api.exception.EventNotFoundException;
import com.workshop.workshop_api.exception.GlobalExceptionHandler;
import com.workshop.workshop_api.model.Event;
import com.workshop.workshop_api.service.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EventControllerTest {

    @Mock
    private EventService eventService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EventController controller = new EventController(eventService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllEventsReturnsAllEvents() throws Exception {
        Event first = createSampleEvent(1L, "Spring Boot Workshop", "Room 101", "Backend", 30);
        Event second = createSampleEvent(2L, "Java 21 Deep Dive", "Auditorium A", "Java", 50);
        when(eventService.findAll()).thenReturn(List.of(first, second));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is(1)))
                .andExpect(jsonPath("$[0].title", is("Spring Boot Workshop")))
                .andExpect(jsonPath("$[1].id", is(2)))
                .andExpect(jsonPath("$[1].title", is("Java 21 Deep Dive")));
    }

    @Test
    void getEventByIdReturnsEventWhenFound() throws Exception {
        Event event = createSampleEvent(1L, "Spring Boot Workshop", "Room 101", "Backend", 30);
        when(eventService.findById(1L)).thenReturn(event);

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.title", is("Spring Boot Workshop")))
                .andExpect(jsonPath("$.venue", is("Room 101")))
                .andExpect(jsonPath("$.category", is("Backend")))
                .andExpect(jsonPath("$.capacity", is(30)));
    }

    @Test
    void getEventByIdReturns404WhenNotFound() throws Exception {
        when(eventService.findById(999L)).thenThrow(new EventNotFoundException(999L));

        mockMvc.perform(get("/api/events/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Event not found with id: 999")));
    }

    @Test
    void createEventReturns201WithSavedEvent() throws Exception {
        Event saved = createSampleEvent(3L, "Docker Basics", "Lab B", "DevOps", 25);
        when(eventService.create(any(Event.class))).thenReturn(saved);

        String requestBody = """
                {
                  "title": "Docker Basics",
                  "venue": "Lab B",
                  "category": "DevOps",
                  "capacity": 25
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(3)))
                .andExpect(jsonPath("$.title", is("Docker Basics")))
                .andExpect(jsonPath("$.venue", is("Lab B")))
                .andExpect(jsonPath("$.category", is("DevOps")))
                .andExpect(jsonPath("$.capacity", is(25)))
                .andExpect(jsonPath("$.registered", is(0)));
    }

    private Event createSampleEvent(Long id, String title, String venue, String category, int capacity) {
        Event event = new Event(title, venue, category, capacity);
        event.setId(id);
        event.setRegistered(0);
        return event;
    }
}
