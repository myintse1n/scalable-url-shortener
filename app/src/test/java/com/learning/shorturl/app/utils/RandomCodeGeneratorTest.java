package com.learning.shorturl.app.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.learning.shorturl.app.utils.generator.RandomCodeGenerator;

public class RandomCodeGeneratorTest {
	
	private RandomCodeGenerator generator;
	
	@BeforeEach
	void setUp() {
		generator = new RandomCodeGenerator();
		ReflectionTestUtils.setField(generator, "length", 6);
	}
	

	@Test
	void generate_returnsCodeOfConfiguredLength() {
	    assertEquals(6, generator.generate().length());
	}

	@Test
	void validate_invalidLength_throws() {
	    ReflectionTestUtils.setField(generator, "length", 0);
	    assertThrows(IllegalArgumentException.class, generator::validate);   // call it manually
	}
	
	@Test
	void generate_usesOnlyBase62Characters() {
		for(int i =0 ; i< 1000; i++) {
			assertTrue(generator.generate().matches("[0-9a-zA-Z]{6}"));
		}
	}
}
