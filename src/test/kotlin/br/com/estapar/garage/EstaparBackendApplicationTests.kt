package br.com.estapar.garage

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest(properties = ["simulator.bootstrap-enabled=false"])
class EstaparBackendApplicationTests {

    @Test
    fun contextLoads() {
    }
}
