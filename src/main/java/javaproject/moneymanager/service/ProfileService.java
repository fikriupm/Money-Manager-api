package javaproject.moneymanager.service;

import java.util.Map;
// import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javaproject.moneymanager.dto.AuthDTO;
import javaproject.moneymanager.dto.ProfileDTO;
import javaproject.moneymanager.entity.ProfileEntity;
import javaproject.moneymanager.repository.ProfileRepository;
import javaproject.moneymanager.util.JwtUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileService {

  private final ProfileRepository profileRepository;
  // private final EmailService emailService;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final JwtUtil jwtUtil;

  @Value("${app.activation.url}")
  private String activationURL;

  public ProfileDTO registerProfile(ProfileDTO profileDTO) {
    ProfileEntity newProfile = toEntity(profileDTO);
    // newProfile.setActivationToken(UUID.randomUUID().toString());
    // auto-activate account immediately so user can login without email
    newProfile.setIsActive(true);
    // newProfile.setActivationToken(null);
    newProfile = profileRepository.save(newProfile);

    return toDTO(newProfile);
  }

  public ProfileEntity toEntity(ProfileDTO profileDTO) {
    return ProfileEntity.builder()
        .id(profileDTO.id())
        .fullName(profileDTO.fullName())
        .email(profileDTO.email())
        .password(passwordEncoder.encode(profileDTO.password()))
        .profileImageUrl(profileDTO.profileImageUrl())
        .createdAt(profileDTO.createdAt())
        .updatedAt(profileDTO.updatedAt())
        .build();
  }

  public ProfileDTO toDTO(ProfileEntity profileEntity) {
    return ProfileDTO.builder()
        .id(profileEntity.getId())
        .fullName(profileEntity.getFullName())
        .email(profileEntity.getEmail())
        .profileImageUrl(profileEntity.getProfileImageUrl())
        .createdAt(profileEntity.getCreatedAt())
        .updatedAt(profileEntity.getUpdatedAt())
        .build();
  }

  public boolean activateProfile(String activationToken){
    return profileRepository.findByActivationToken(activationToken)
      .map(profile -> {
        profile.setIsActive(true);
        profileRepository.save(profile);
        return true;
      }).orElse(false);
  }

  public boolean isAccountActive(String email){
    return profileRepository.findByEmail(email)
      .map(ProfileEntity::getIsActive)
      .orElse(false);
  }  

  public ProfileEntity getCurrentProfile(){
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return profileRepository.findByEmail(authentication.getName())
      .orElseThrow(() -> new UsernameNotFoundException("Profile not found with email:" + authentication.getName()));
  }

  public ProfileDTO getPublicProfile(String email){
    ProfileEntity currentUser = null;
    if (email == null) {
    currentUser = getCurrentProfile();
    } else {
      currentUser = profileRepository.findByEmail(email)
          .orElseThrow(() -> new UsernameNotFoundException("Profile not found with email:" + email));
    }

    return ProfileDTO.builder()
      .id(currentUser.getId())
      .fullName(currentUser.getFullName())
      .email(currentUser.getEmail())
      .profileImageUrl(currentUser.getProfileImageUrl())
      .createdAt(currentUser.getCreatedAt())
      .updatedAt(currentUser.getUpdatedAt())
      .build();
  }

  public Map<String, Object> authenticateAndGenerateToken(AuthDTO authDTO){
    try {
      authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(authDTO.email(), authDTO.password()));
      //generate jwt token
      String token = jwtUtil.generateToken(authDTO.email());
      return Map.of(
        "token", token,
        "user", getPublicProfile(authDTO.email())
        );
      }catch (Exception e) {
        throw new RuntimeException("Invalid login credentials");
    }
  }
}

