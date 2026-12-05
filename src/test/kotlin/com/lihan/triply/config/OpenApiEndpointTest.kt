package com.lihan.triply.config

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiEndpointTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `GET v3 api-docs without trailing slash should return 200 with OpenAPI spec`() {
        mockMvc.get("/v3/api-docs")
            .andExpect {
                status { isOk() }
                jsonPath("$.openapi") { exists() }
                jsonPath("$.paths['/auth/login']") { exists() }
                jsonPath("$.components.securitySchemes.bearerAuth.scheme") { value("bearer") }
                jsonPath("$.paths['/auth/me'].get.security[0].bearerAuth") { exists() }
                jsonPath("$.paths['/auth/logout'].post.security[0].bearerAuth") { exists() }
                jsonPath("$.paths['/auth/login'].post.responses['401']") { exists() }
                jsonPath("$.paths['/auth/register'].post.responses['409']") { exists() }
            }
    }

    @Test
    fun `GET swagger-ui index html should return 200`() {
        mockMvc.get("/swagger-ui/index.html")
            .andExpect {
                status { isOk() }
            }
    }

    @Test
    fun `GET v3 api-docs with trailing slash should return 404`() {
        mockMvc.get("/v3/api-docs/")
            .andExpect {
                status { isNotFound() }
            }
    }
}
