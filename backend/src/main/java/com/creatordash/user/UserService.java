package com.creatordash.user;

import com.creatordash.common.exception.BadRequestException;
import com.creatordash.common.exception.NotFoundException;
import com.creatordash.user.dto.UpdateProfileRequest;
import com.creatordash.user.dto.UserResponse;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> NotFoundException.of("User", userId));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID userId) {
        return UserResponse.from(getUser(userId));
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getUser(userId);
        user.setDisplayName(request.displayName().trim());
        user.setDefaultPlatform(request.defaultPlatform());
        user.setTimeZone(validateZone(request.timeZone()));
        return UserResponse.from(user);
    }

    /**
     * The user's IANA time zone drives all date bucketing in analytics, so reject unknown zones early.
     */
    public ZoneId zoneOf(User user) {
        return ZoneId.of(user.getTimeZone());
    }

    private String validateZone(String timeZone) {
        try {
            return ZoneId.of(timeZone).getId();
        } catch (DateTimeException ex) {
            throw new BadRequestException("Unknown time zone: " + timeZone);
        }
    }
}
