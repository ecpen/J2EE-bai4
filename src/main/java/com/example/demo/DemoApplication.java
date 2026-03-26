package com.example.demo;

import com.example.demo.entity.Category;
import com.example.demo.service.CategoryService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
	}

	@Bean
	public CommandLineRunner dataLoader(CategoryService categoryService) {
		return args -> {
			if (categoryService.getAll().isEmpty()) {
				Category c1 = new Category(); c1.setName("Điện thoại");
				Category c2 = new Category(); c2.setName("Laptop");
				categoryService.save(c1);
				categoryService.save(c2);
			}
		};
	}
}
