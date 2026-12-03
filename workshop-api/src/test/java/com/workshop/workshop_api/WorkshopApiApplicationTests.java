package com.workshop.workshop_api;

import com.workshop.workshop_api.controller.EventController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class WorkshopApiApplicationTests {

	@Autowired
	private EventController eventController;

	@Test
	void contextLoads() {
		assertNotNull(eventController);
	}

}
