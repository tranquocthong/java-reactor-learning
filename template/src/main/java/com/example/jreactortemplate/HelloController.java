package com.example.jreactortemplate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class HelloController {

    @GetMapping("/hello")
    public Mono<String> hello() {
        return Mono.just("Hello World from Spring Boot with Reactor!");
    }

    @GetMapping("/hello-delayed")
    public Mono<String> helloDelayed() {
        return Mono.just("Hello World (delayed) from Spring Boot with Reactor!")
                .delayElement(java.time.Duration.ofSeconds(2));
    }
}
