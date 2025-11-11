package com.allcode.s3handler.configuration

import org.apache.tomcat.util.codec.binary.Base64
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.util.AntPathMatcher
import org.springframework.web.filter.OncePerRequestFilter
import java.security.KeyFactory
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import javax.annotation.PostConstruct
import javax.servlet.FilterChain
import javax.servlet.http.HttpServletRequest
import javax.servlet.http.HttpServletResponse

@Component
class SecurityTokenFilter : OncePerRequestFilter() {

    @Value("\${auth.token.publicKey}")
    lateinit var publicKeyString: String

    lateinit var publicKey:PublicKey

    private val publicPatterns = listOf(
        "/_health",
        "/_health/**",
    )

    @PostConstruct
    fun configure(){
        val keyBytes = Base64.decodeBase64(publicKeyString)
        this.publicKey= KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
    }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, filterChain: FilterChain) {
        filterChain.doFilter(request,response)
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        /** Options method, used by CORS requires no auth. */
        if(HttpMethod.OPTIONS.matches(request.method)){
            return true
        }
        val pathMatcher = AntPathMatcher()
        return publicPatterns.stream().anyMatch { p -> pathMatcher.match(p, request.servletPath) }
    }
}
