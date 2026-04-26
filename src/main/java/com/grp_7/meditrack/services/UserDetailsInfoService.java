package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.UserDTO;
import com.grp_7.meditrack.utilities.UserDetailsInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsInfoService implements UserDetailsService {

    @Autowired
    private UserService userService;
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserDTO userInfo = userService.getUserInfo(username);
        UserDetailsInfo userDetailsInfo = new UserDetailsInfo(
                userInfo.getEmail(),
                userInfo.getPassword(),
                userInfo.getRoles(),
                "ACTIVE".equalsIgnoreCase(userInfo.getStatus())
        );
        return userDetailsInfo;
    }
}
