package com.lostlink.config;

import com.lostlink.model.User;
import com.lostlink.LostLinkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Service adapting Spring Security authentication to MySQL Users table.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final LostLinkService lostLinkService;

    @Autowired
    public CustomUserDetailsService(LostLinkService lostLinkService) {
        this.lostLinkService = lostLinkService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = lostLinkService.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("No campus user registered with email: " + email));
        return new CustomUserDetails(user);
    }
}

