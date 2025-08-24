package com.store.OrderService;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableFeignClients
public class OrderServiceApplication {

	public static void main(String[] args) {

		SpringApplication.run(OrderServiceApplication.class, args);
	}

	/*
	used to make Http requests (Get, Post, Put, Delete) to RESTful web services from your application.
	(or) helps communicate with other microservices or external APIs.
 	*/
	@Bean
	@LoadBalanced //helps RestTemplate know how to find and talk to other services by name, not IP address
	public RestTemplate restTemplate(){
		return new RestTemplate();
	}
}
