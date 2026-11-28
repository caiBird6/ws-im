package com.caibird.im;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com/caibird/im/mapper")
@SpringBootApplication
public class WsImApplication {

    public static void main(String[] args) {
        SpringApplication.run(WsImApplication.class, args);
    }

}
