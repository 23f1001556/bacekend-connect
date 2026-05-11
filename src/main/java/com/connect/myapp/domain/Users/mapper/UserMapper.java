package com.connect.myapp.domain.Users.mapper;

import com.connect.myapp.domain.Subject.dto.SubjectDTO;
import com.connect.myapp.domain.Users.dto.SocialLinkDTO;
import com.connect.myapp.domain.Skills.dto.UserSkillDTO;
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
                                .id(user.getId())
                                .email(user.getEmail())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .userName(user.getUsername())
                                .bio(user.getBio())
                                .profilePicUrl(user.getProfilePicUrl())
                                .resumeUrl(user.getResumeUrl())
                                .bannerUrl(user.getBannerUrl())
                                .academicLevel(user.getAcademicLevel() != null ? user.getAcademicLevel().name() : null)
                                .isProfessional(user.isProfessional())
                                .state(user.getState())
                                .city(user.getCity())
                                .currentCompany(user.getCurrentCompany())
                                .currentSubjects(user.getSubjects().stream()
                                                .filter(us -> us != null && us.getSubject() != null)
                                                .map(us -> {
                                                        SubjectDTO dto = new SubjectDTO();
                                                        dto.setId(us.getSubject().getId());
                                                        dto.setSubjectCode(us.getSubject().getName()); // Use name as code if no separate code exists
                                                        dto.setSubjectName(us.getSubject().getName());
                                                        dto.setName(us.getSubject().getName());
                                                        dto.setShareToken(us.getSubject().getShareToken());
                                                        return dto;
                                                })
                                                .collect(Collectors.toSet()))
                                .role(user.getRole())
                                .status(user.getStatus())
                                .socialLinks(user.getSocialLinks().stream()
                                                .map(sl -> SocialLinkDTO.builder()
                                                                .id(sl.getId())
                                                                .platform(sl.getPlatform().name())
                                                                .url(sl.getUrl())
                                                                .label(sl.getLabel())
                                                                .build())
                                                .collect(Collectors.toList()))
                                .skills(user.getSkills().stream()
                                                .filter(sk -> sk != null && sk.getSkill() != null)
                                                .map(sk -> new UserSkillDTO(sk.getSkill().getName(),
                                                                sk.getSkill().getIcon()))
                                                .collect(Collectors.toList()))
                                .notificationsEnabled(user.getNotificationsEnabled())
                                .build();
        }

        /**
         * Fast version of DTO mapping for common identity checks.
         * Skips mapping large collections like skills and subjects.
         */
        public UserPortfolioDTO toBasicDTO(User user) {
                if (user == null) return null;

                return UserPortfolioDTO.builder()
                                .id(user.getId())
                                .email(user.getEmail())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .userName(user.getUsername())
                                .profilePicUrl(user.getProfilePicUrl())
                                .role(user.getRole())
                                .status(user.getStatus())
                                .academicLevel(user.getAcademicLevel() != null ? user.getAcademicLevel().name() : null)
                                .isProfessional(user.isProfessional())
                                .currentCompany(user.getCurrentCompany())
                                .state(user.getState())
                                .city(user.getCity())
                                .notificationsEnabled(user.getNotificationsEnabled())
                                .build();
        }
}
