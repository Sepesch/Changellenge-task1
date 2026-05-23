package com.challange.test1

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import com.challange.test1.config.TaskProcessorProperties

@SpringBootApplication
@EnableConfigurationProperties(TaskProcessorProperties::class)
class Test1Application

fun main(args: Array<String>) {
    runApplication<Test1Application>(*args)
}