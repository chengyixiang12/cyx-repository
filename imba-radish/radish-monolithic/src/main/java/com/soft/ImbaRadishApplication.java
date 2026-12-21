package com.soft;

//import com.soft.common.handle.EnvLoaderHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableCaching
@EnableScheduling
@Slf4j
public class ImbaRadishApplication {

    public static void main(String[] args) {
//        SpringApplicationBuilder initializers = new SpringApplicationBuilder(ImbaRadishApplication.class);
//        initializers.initializers(new EnvLoaderHandler());
//        initializers.run(args);
        SpringApplication.run(ImbaRadishApplication.class, args);
    }
}
