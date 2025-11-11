package com.allcode.s3handler.configuration

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
class SpringSecurityConfig : WebSecurityConfigurerAdapter() {
    @Autowired
    lateinit var securityTokenFilter: SecurityTokenFilter

    @Throws(Exception::class)
    override fun configure(http: HttpSecurity) {
        http.cors()
            .and()
            .authorizeRequests()
            .antMatchers("**").permitAll()
            .anyRequest().authenticated()
            .and()
            .csrf().disable()
            .addFilterBefore(securityTokenFilter, UsernamePasswordAuthenticationFilter::class.java)
    }

}
