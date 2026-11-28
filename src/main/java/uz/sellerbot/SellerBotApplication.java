package uz.sellerbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SellerBotApplication {
    public static void main(String[] args) {
        SpringApplication.run(SellerBotApplication.class, args);
    }
}
