package com.connect.myapp.domain.Users.service;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.repository.UserRepository;
import com.connect.myapp.domain.Subject.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final Map<String, String> SKILL_ICONS;

    static {
        // Using LinkedHashMap to maintain priority (e.g. check "javascript" before
        // "java")
        SKILL_ICONS = new LinkedHashMap<>();
        SKILL_ICONS.put("javascript", "fa-brands fa-node-js"); // Check specific first
        SKILL_ICONS.put("node", "fa-brands fa-node-js"); // Added broad match for 'node'
        SKILL_ICONS.put("js", "fa-brands fa-node-js"); // Added broad match for 'js'
        SKILL_ICONS.put("next.js", "fa-brands fa-node-js"); // Adding Next.js
        SKILL_ICONS.put("react native", "fa-solid fa-mobile-screen");
        SKILL_ICONS.put("reactjs", "fa-brands fa-react");
        SKILL_ICONS.put("react", "fa-brands fa-react");
        SKILL_ICONS.put("angular", "fa-brands fa-angular");
        SKILL_ICONS.put("vue", "fa-brands fa-vuejs");
        SKILL_ICONS.put("nodejs", "fa-brands fa-node-js");

        // Back-End and Database
        SKILL_ICONS.put("java", "fa-brands fa-java");
        SKILL_ICONS.put("python", "fa-brands fa-python");
        SKILL_ICONS.put("express", "fa-solid fa-server");
        SKILL_ICONS.put("spring", "fa-solid fa-leaf");
        SKILL_ICONS.put("postgresql", "fa-solid fa-database");
        SKILL_ICONS.put("postgres", "fa-solid fa-database");
        SKILL_ICONS.put("sql", "fa-solid fa-database");
        SKILL_ICONS.put("redis", "fa-solid fa-database");
        SKILL_ICONS.put("mongodb", "fa-solid fa-database");
        SKILL_ICONS.put("mongo", "fa-solid fa-database");
        SKILL_ICONS.put("db", "fa-solid fa-database");
        SKILL_ICONS.put("mysql", "fa-solid fa-database");
        SKILL_ICONS.put("c++", "fa-solid fa-code");
        SKILL_ICONS.put("c#", "fa-solid fa-code");
        SKILL_ICONS.put("cpp", "fa-solid fa-code");
        SKILL_ICONS.put(" c ", "fa-solid fa-code");
        SKILL_ICONS.put("rust", "fa-solid fa-code");

        // Front-End Technologies
        SKILL_ICONS.put("html", "fa-brands fa-html5");
        SKILL_ICONS.put("css", "fa-brands fa-css3-alt");
        SKILL_ICONS.put("sass", "fa-brands fa-sass");
        SKILL_ICONS.put("webpack", "fa-solid fa-gear");
        SKILL_ICONS.put("frontend", "fa-solid fa-laptop-code");

        // Cloud, CI/CD, and DevOps
        SKILL_ICONS.put("git", "fa-brands fa-git-alt");
        SKILL_ICONS.put("github", "fa-brands fa-github");
        SKILL_ICONS.put("gitlab", "fa-brands fa-gitlab");
        SKILL_ICONS.put("bitbucket", "fa-brands fa-bitbucket");
        SKILL_ICONS.put("aws", "fa-brands fa-aws");
        SKILL_ICONS.put("azure", "fa-solid fa-cloud");
        SKILL_ICONS.put("gcp", "fa-brands fa-google");
        SKILL_ICONS.put("google cloud", "fa-brands fa-google");
        SKILL_ICONS.put("docker", "fa-brands fa-docker");
        SKILL_ICONS.put("kubernetes", "fa-solid fa-dharmachakra");
        SKILL_ICONS.put("container", "fa-solid fa-box-archive");
        SKILL_ICONS.put("devops", "fa-solid fa-infinity");
        SKILL_ICONS.put("ci/cd", "fa-solid fa-repeat");
        SKILL_ICONS.put("automation", "fa-solid fa-robot");
        SKILL_ICONS.put("jenkins", "fa-brands fa-jenkins");
        SKILL_ICONS.put("terraform", "fa-solid fa-mountain");

        // Mobile Development
        SKILL_ICONS.put("android", "fa-brands fa-android");
        SKILL_ICONS.put("flutter", "fa-solid fa-mobile-button");
        SKILL_ICONS.put("xamarin", "fa-solid fa-mobile");
        SKILL_ICONS.put("mobile", "fa-solid fa-mobile");

        // Design Tools
        SKILL_ICONS.put("design", "fa-solid fa-palette");
        SKILL_ICONS.put("ui", "fa-solid fa-wand-magic-sparkles");
        SKILL_ICONS.put("ux", "fa-solid fa-user-check");
        SKILL_ICONS.put("figma", "fa-brands fa-figma");
        SKILL_ICONS.put("adobe", "fa-solid fa-pen-nib");
        SKILL_ICONS.put("sketch", "fa-brands fa-sketch");

        // Data Science and ML
        SKILL_ICONS.put("data science", "fa-solid fa-chart-line");
        SKILL_ICONS.put("machine learning", "fa-solid fa-brain");
        SKILL_ICONS.put("ml", "fa-solid fa-microchip");
        SKILL_ICONS.put("tensorflow", "fa-solid fa-microchip");
        SKILL_ICONS.put("pytorch", "fa-solid fa-fire");
        SKILL_ICONS.put("pandas", "fa-solid fa-table");
        SKILL_ICONS.put("scikit-learn", "fa-solid fa-vial");

        // Apple Technologies
        SKILL_ICONS.put("apple", "fa-brands fa-apple");
        SKILL_ICONS.put("swift", "fa-brands fa-swift");
        SKILL_ICONS.put("objective-c", "fa-brands fa-apple");
        SKILL_ICONS.put("ios", "fa-brands fa-apple");

        // Linux and Systems
        SKILL_ICONS.put("linux", "fa-brands fa-linux");
        SKILL_ICONS.put("bash", "fa-solid fa-terminal");
        SKILL_ICONS.put("shell", "fa-solid fa-terminal");

        // Other Skills
        SKILL_ICONS.put("server", "fa-solid fa-server");
        SKILL_ICONS.put("backend", "fa-solid fa-gears");

        // Default Icon
        SKILL_ICONS.put("default", "fa-solid fa-bolt");
    }

    private final UserRepository userRepository;
    private final SubjectService subjectService;
    private final com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository;
    private final com.connect.myapp.domain.Users.repository.UserSkillRepository userSkillRepository;
    private final com.connect.myapp.domain.Skills.repository.SkillRepository skillRepository;
    private final com.connect.myapp.domain.Users.mapper.UserMapper userMapper;
    private final com.connect.myapp.domain.Announcements.service.AnnouncementService announcementService;
    private final com.connect.myapp.domain.Subject.service.SubjectResourceService resourceService;

    @org.springframework.beans.factory.annotation.Value("${app.admin-email}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${app.allowed-domains}")
    private String allowedDomains;

    @Autowired
    public UserService(UserRepository userRepository,
            SubjectService subjectService,
            com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository,
            com.connect.myapp.domain.Users.repository.UserSkillRepository userSkillRepository,
            com.connect.myapp.domain.Skills.repository.SkillRepository skillRepository,
            com.connect.myapp.domain.Users.mapper.UserMapper userMapper,
            com.connect.myapp.domain.Announcements.service.AnnouncementService announcementService,
            com.connect.myapp.domain.Subject.service.SubjectResourceService resourceService) {
        this.userRepository = userRepository;
        this.subjectService = subjectService;
        this.socialLinkRepository = socialLinkRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillRepository = skillRepository;
        this.userMapper = userMapper;
        this.announcementService = announcementService;
        this.resourceService = resourceService;
    }

    @org.springframework.cache.annotation.CacheEvict(value = {"admin_users", "admin_stats_v2"}, allEntries = true)
    @Transactional
    public User registerUser(UserRegistrationDTO registrationDTO) {
        String email = registrationDTO.getEmail();

        UserRole assignedRole = UserRole.NORMAL_USER;
        String[] domains = allowedDomains.split(",");
        boolean isAllowed = email.equalsIgnoreCase(adminEmail);
        
        if (isAllowed) {
            assignedRole = UserRole.ADMIN;
        } else {
            for (String d : domains) {
                if (email.endsWith(d.trim())) {
                    isAllowed = true;
                    break;
                }
            }
        }

        if (!isAllowed) {
            throw new RuntimeException("Access Denied: Only organization-specific emails are allowed.");
        }

        String collegeId = email.split("@")[0];

        User user = User.builder()
                .email(email)
                .collegeId(collegeId)
                .username(collegeId)
                .firstName(registrationDTO.getFirstName())
                .lastName(registrationDTO.getLastName())
                .providerId(registrationDTO.getProviderId())
                .authProvider(registrationDTO.getAuthProvider())
                .academicLevel(registrationDTO.getAcademicLevel())
                .state(registrationDTO.getState())
                .city(registrationDTO.getCity())
                .profilePicUrl(registrationDTO.getProfilePicUrl())
                .role(assignedRole)
                .status(UserStatus.ACTIVE)
                .build();

        User savedUser = userRepository.save(user);
        
        // Save Social Links if provided
        List<com.connect.myapp.domain.Users.entity.SocialLink> socialLinks = new ArrayList<>();
        if (registrationDTO.getLinkedin() != null && !registrationDTO.getLinkedin().isBlank()) {
            socialLinks.add(com.connect.myapp.domain.Users.entity.SocialLink.builder()
                .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform.LINKEDIN)
                .url(normalizeSocialLink(registrationDTO.getLinkedin(), "LINKEDIN"))
                .label("LinkedIn")
                .user(savedUser)
                .build());
        }
        if (registrationDTO.getGithub() != null && !registrationDTO.getGithub().isBlank()) {
            socialLinks.add(com.connect.myapp.domain.Users.entity.SocialLink.builder()
                .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform.GITHUB)
                .url(normalizeSocialLink(registrationDTO.getGithub(), "GITHUB"))
                .label("GitHub")
                .user(savedUser)
                .build());
        }
        if (registrationDTO.getInstagram() != null && !registrationDTO.getInstagram().isBlank()) {
            socialLinks.add(com.connect.myapp.domain.Users.entity.SocialLink.builder()
                .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform.INSTAGRAM)
                .url(normalizeSocialLink(registrationDTO.getInstagram(), "INSTAGRAM"))
                .label("Instagram")
                .user(savedUser)
                .build());
        }
        if (registrationDTO.getWebsite() != null && !registrationDTO.getWebsite().isBlank()) {
            socialLinks.add(com.connect.myapp.domain.Users.entity.SocialLink.builder()
                .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform.PORTFOLIO)
                .url(normalizeSocialLink(registrationDTO.getWebsite(), "GENERAL"))
                .label("Portfolio")
                .user(savedUser)
                .build());
        }
        
        if (!socialLinks.isEmpty()) {
            socialLinkRepository.saveAll(socialLinks);
            savedUser.getSocialLinks().addAll(socialLinks);
        }

        // Reclaim any orphaned content!
        announcementService.reclaimOrphanedPosts(savedUser);
        resourceService.reclaimOrphanedResources(savedUser);

        return savedUser;
    }

    @org.springframework.cache.annotation.CacheEvict(value = {"admin_users", "admin_stats_v2"}, allEntries = true)
    @Transactional
    public User autoRegisterAdmin(String email, String firstName, String lastName, String providerId, String picUrl) {
        String collegeId = email.split("@")[0];
        User admin = User.builder()
                .email(email)
                .collegeId(collegeId)
                .username(collegeId)
                .firstName(firstName)
                .lastName(lastName)
                .providerId(providerId)
                .authProvider("GOOGLE")
                .role(UserRole.ADMIN)
                .status(UserStatus.ACTIVE)
                .profilePicUrl(picUrl)
                .academicLevel(com.connect.myapp.domain.Users.entity.enums.AcademicLevel.FOUNDATION) // Required field
                .build();

        User saved = userRepository.save(admin);
        
        // RECLAIM!
        announcementService.reclaimOrphanedPosts(saved);
        resourceService.reclaimOrphanedResources(saved);
        
        return saved;
    }

    public Optional<User> getUserById(UUID userId) {
        return userRepository.findById(userId);
    }

    public Optional<UserPortfolioDTO> getUserDtoById(UUID userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getStatus() != UserStatus.DELETED && 
                               user.getStatus() != UserStatus.DEACTIVATED)
                .map(userMapper::toPortfolioDTO);
    }

    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @org.springframework.cache.annotation.Cacheable(value = "user_profiles_v2", key = "#email", unless = "#result == null")
    @Transactional(readOnly = true)
    public Optional<UserPortfolioDTO> getUserDtoByEmail(String email) {
        return userRepository.findByEmail(email)
                .filter(user -> user.getStatus() != UserStatus.DELETED && 
                               user.getStatus() != UserStatus.DEACTIVATED)
                .map(userMapper::toPortfolioDTO);
    }

    @org.springframework.cache.annotation.Cacheable(value = "user_profiles_v2", key = "#username", unless = "#result == null")
    @Transactional(readOnly = true)
    public Optional<UserPortfolioDTO> getUserDtoByUsername(String username) {
        System.out.println(">>> [CACHE MISS] Fetching Profile for @" + username + " from DATABASE...");
        return userRepository.findByUsername(username)
                .filter(user -> user.getStatus() != UserStatus.DELETED && 
                               user.getStatus() != UserStatus.DEACTIVATED)
                .map(userMapper::toPortfolioDTO);
    }

    private String normalizeSocialLink(String input, String platform) {
        if (input == null || input.isBlank()) return input;
        String clean = input.trim().split("\\?")[0]; // Strip tracking params immediately
        
        // Remove trailing slashes
        if (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);

        if ("LINKEDIN".equalsIgnoreCase(platform)) {
            if (clean.contains("linkedin.com/in/")) {
                // Keep the path after /in/
                String handle = clean.substring(clean.indexOf("/in/") + 4);
                return "https://www.linkedin.com/in/" + handle;
            } else if (!clean.contains("linkedin.com")) {
                // Assume it's just a handle
                return "https://www.linkedin.com/in/" + clean.replaceAll("^@+", "");
            }
        } else if ("GITHUB".equalsIgnoreCase(platform)) {
            if (clean.contains("github.com/")) {
                String handle = clean.substring(clean.indexOf("github.com/") + 11);
                return "https://github.com/" + handle;
            } else if (!clean.contains("github.com")) {
                return "https://github.com/" + clean.replaceAll("^@+", "");
            }
        } else if ("INSTAGRAM".equalsIgnoreCase(platform)) {
            if (clean.contains("instagram.com/")) {
                String handle = clean.substring(clean.indexOf("instagram.com/") + 14);
                return "https://www.instagram.com/" + handle;
            } else if (!clean.contains("instagram.com")) {
                return "https://www.instagram.com/" + clean.replaceAll("^@+", "");
            }
        }

        // Default sanitization for general URLs
        if (clean.toLowerCase().startsWith("http://") || clean.toLowerCase().startsWith("https://")) {
            return clean;
        }
        return "https://" + clean.replaceAll("^/+", "");
    }

    private String sanitizeUrl(String url) {
        return normalizeSocialLink(url, "GENERAL");
    }

    private String determineIcon(String skillName) {
        String name = skillName.toLowerCase();
        for (Map.Entry<String, String> entry : SKILL_ICONS.entrySet()) {
            if (name.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "fa-bolt";
    }

    @org.springframework.cache.annotation.CacheEvict(value = {"user_profiles_v2", "user_directory_v2", "admin_users", "admin_stats_v2"}, allEntries = true)
    @Transactional
    public UserPortfolioDTO updateProfile(String email, UserPortfolioDTO updateDTO) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (updateDTO.getBio() != null)
            user.setBio(updateDTO.getBio());
        if (updateDTO.getFirstName() != null)
            user.setFirstName(updateDTO.getFirstName());
        if (updateDTO.getLastName() != null)
            user.setLastName(updateDTO.getLastName());
        if (updateDTO.getProfilePicUrl() != null)
            user.setProfilePicUrl(updateDTO.getProfilePicUrl());
        
        if (updateDTO.getResumeUrl() != null)
            user.setResumeUrl(sanitizeUrl(updateDTO.getResumeUrl()));
        else
            user.setResumeUrl(null); // allow clearing the resume link

        if (updateDTO.getBannerUrl() != null)
            user.setBannerUrl(updateDTO.getBannerUrl());
        else
            user.setBannerUrl(null); // allow clearing the banner

        if (updateDTO.getAcademicLevel() != null)
            user.setAcademicLevel(com.connect.myapp.domain.Users.entity.enums.AcademicLevel.fromString(updateDTO.getAcademicLevel()));
        if (updateDTO.getState() != null)
            user.setState(updateDTO.getState());
        if (updateDTO.getCity() != null)
            user.setCity(updateDTO.getCity());
        if (updateDTO.getCurrentCompany() != null)
            user.setCurrentCompany(updateDTO.getCurrentCompany());
        user.setProfessional(updateDTO.isProfessional());
        if (updateDTO.getNotificationsEnabled() != null) {
            user.setNotificationsEnabled(updateDTO.getNotificationsEnabled());
        }

        // Update Social Links
        if (updateDTO.getSocialLinks() != null) {
            user.getSocialLinks().clear();
            List<com.connect.myapp.domain.Users.entity.SocialLink> newLinks = updateDTO.getSocialLinks().stream()
                    .map(dto -> com.connect.myapp.domain.Users.entity.SocialLink.builder()
                            .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform
                                    .fromString(dto.getPlatform()))
                            .url(normalizeSocialLink(dto.getUrl(), dto.getPlatform()))
                            .label(dto.getLabel())
                            .user(user)
                            .build())
                    .collect(java.util.stream.Collectors.toList());
            user.getSocialLinks().addAll(newLinks);
        }

        // Update Skills
        if (updateDTO.getSkills() != null) {
            user.getSkills().clear();
            
            java.util.List<String> skillNames = updateDTO.getSkills().stream()
                    .map(com.connect.myapp.domain.Skills.dto.UserSkillDTO::getSkillName)
                    .collect(java.util.stream.Collectors.toList());
            
            // Batch fetch existing skills
            java.util.Map<String, com.connect.myapp.domain.Skills.entity.Skill> skillMap = skillRepository.findByNameIn(skillNames).stream()
                    .collect(java.util.stream.Collectors.toMap(com.connect.myapp.domain.Skills.entity.Skill::getName, s -> s));

            java.util.List<com.connect.myapp.domain.Users.entity.UserSkill> newSkills = updateDTO.getSkills().stream()
                    .map(dto -> {
                        com.connect.myapp.domain.Skills.entity.Skill skill = skillMap.get(dto.getSkillName());
                        if (skill == null) {
                            skill = new com.connect.myapp.domain.Skills.entity.Skill();
                            skill.setName(dto.getSkillName());
                            skill.setIcon(determineIcon(dto.getSkillName()));
                            skill = skillRepository.save(skill);
                            skillMap.put(dto.getSkillName(), skill);
                        } else {
                            if (skill.getIcon() == null || "fa-bolt".equals(skill.getIcon())) {
                                skill.setIcon(determineIcon(dto.getSkillName()));
                                skill = skillRepository.save(skill);
                            }
                        }
                        
                        com.connect.myapp.domain.Users.entity.UserSkill us = new com.connect.myapp.domain.Users.entity.UserSkill();
                        us.setUser(user);
                        us.setSkill(skill);
                        return us;
                    })
                    .collect(java.util.stream.Collectors.toList());
            user.getSkills().addAll(newSkills);
        }

        // Update Subjects
        if (updateDTO.getCurrentSubjects() != null) {
            subjectService.syncUserSubjects(user, updateDTO.getCurrentSubjects().stream()
                    .map(com.connect.myapp.domain.Subject.dto.SubjectDTO::getSubjectCode)
                    .collect(java.util.stream.Collectors.toSet()));
        }

        User saved = userRepository.saveAndFlush(user);
        return userMapper.toPortfolioDTO(saved);
    }

    @org.springframework.cache.annotation.Cacheable(value = "user_directory_v2", 
        key = "'page_' + #pageable.pageNumber + '_s_' + #search + '_f_' + #filter + '_st_' + #meState")
    @Transactional(readOnly = true)
    public com.connect.myapp.domain.Users.dto.PaginatedResponse<UserPortfolioDTO> getPaginatedDirectoryUsers(
            org.springframework.data.domain.Pageable pageable, String search, String filter, String meState) {
        
        Boolean isProfessional = "PROFESSIONAL".equals(filter) ? true : null;
        String state = "REGION".equals(filter) ? meState : null;
        
        org.springframework.data.domain.Page<com.connect.myapp.domain.Users.entity.User> page = 
                userRepository.findByFiltersPaginated(search, isProfessional, state, pageable);
        
        long grandTotal = userRepository.count(); // We can cache this if needed
        
        return com.connect.myapp.domain.Users.dto.PaginatedResponse.<UserPortfolioDTO>builder()
                .content(page.getContent().stream().map(userMapper::toBasicDTO).collect(java.util.stream.Collectors.toList()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .grandTotal(grandTotal)
                .last(page.isLast())
                .build();
    }

    @org.springframework.cache.annotation.Cacheable(value = "user_directory_v2", key = "'all'")
    @Transactional(readOnly = true)
    public List<UserPortfolioDTO> getAllDirectoryUsers() {
        System.out.println(">>> [CACHE MISS] Fetching Student Directory from DATABASE...");
        return userRepository.findAllActive(UserStatus.ACTIVE).stream()
                .map(userMapper::toBasicDTO)
                .collect(Collectors.toList());
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> searchUsers(String query) {
        return userRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
                        query, query, query);
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean isEmailRegistered(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional
    public User saveRawUser(User user) {
        return userRepository.save(user);
    }

    @Transactional
    public void deleteOwnAccount(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus(UserStatus.DEACTIVATED);
        userRepository.save(user);
    }

    @org.springframework.cache.annotation.CacheEvict(value = {"admin_users", "admin_stats_v2"}, allEntries = true)
    @Transactional
    public void adminDeleteUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus(UserStatus.DELETED);
        userRepository.save(user);
    }
}
