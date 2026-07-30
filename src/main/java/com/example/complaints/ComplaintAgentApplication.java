package com.example.complaints;

import com.example.complaints.config.AgentProperties;
import com.example.complaints.config.ComplaintPolicyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({ComplaintPolicyProperties.class, AgentProperties.class})
public class ComplaintAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(ComplaintAgentApplication.class, args);
    }
}
