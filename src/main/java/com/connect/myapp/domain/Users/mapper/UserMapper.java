package com.connect.myapp.domain.Users.mapper;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserPortfolioDTO toPortfolioDTO(User user) {
        if (user == null)
            return null;

        return UserPortfolioDTO.builder()
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .userName(user.getUsername())
                .bio(user.getBio())
                .profilePicUrl(user.getProfilePicUrl())
                .academicLevel(user.getAcademicLevel())
                .isProfessional(user.isProfessional())
                .state(user.getState())
                .currentCompany(user.getCurrentCompany())
                .build();
    }
}
