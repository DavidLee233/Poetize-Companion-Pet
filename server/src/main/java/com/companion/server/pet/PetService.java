package com.companion.server.pet;

import com.companion.server.api.ApiException;
import com.companion.server.game.GameRepository;
import com.companion.server.membership.MembershipService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PetService {

    private static final Map<String, InteractionEffect> EFFECTS = Map.of(
            "PET", new InteractionEffect(3, 8, 0, 0, "舒服得眯起眼睛了。"),
            "FEED", new InteractionEffect(5, 3, 20, 2, "吃饱啦，感觉充满了幸福。"),
            "PLAY", new InteractionEffect(8, 15, -8, -12, "玩得好开心，还想再来一次！"),
            "REST", new InteractionEffect(2, 2, -5, 25, "休息了一会儿，精神恢复了。"));

    private final PetRepository petRepository;
    private final GameRepository gameRepository;
    private final MembershipService membershipService;

    public PetService(PetRepository petRepository, GameRepository gameRepository, MembershipService membershipService) {
        this.petRepository = petRepository;
        this.gameRepository = gameRepository;
        this.membershipService = membershipService;
    }

    @Transactional
    public PetProfile getOrCreate(Long userId) {
        return petRepository.findByUserId(userId).orElseGet(() -> petRepository.create(userId));
    }

    public PetSpeciesCatalog listPublicSpecies(Long userId) {
        int totalScore = userId == null ? 0 : gameRepository.totalBestScore(userId);
        boolean member = userId != null && !membershipService.getOverview(userId).free();
        Set<String> redeemed = userId == null ? Set.of() : new HashSet<>(petRepository.listRedeemedSpecies(userId));
        List<PetSpeciesView> species = petRepository.listSpecies(true).stream()
                .map(config -> toView(config, userId, totalScore, member, redeemed.contains(config.speciesCode())))
                .toList();
        return new PetSpeciesCatalog(totalScore, member, species);
    }

    public List<PetSpeciesConfig> listAdminSpecies() {
        return petRepository.listSpecies(false);
    }

    @Transactional
    public PetSpeciesView redeemSpecies(Long userId, String code) {
        String normalizedCode = normalizeCode(code);
        PetSpeciesConfig config = findEnabledSpecies(normalizedCode);
        int totalScore = gameRepository.totalBestScore(userId);
        boolean member = !membershipService.getOverview(userId).free();
        boolean redeemed = petRepository.isSpeciesRedeemed(userId, normalizedCode);
        PetSpeciesView current = toView(config, userId, totalScore, member, redeemed);
        if (current.unlocked()) return current;
        if (Boolean.TRUE.equals(config.membershipOnly()) || "PREMIUM".equals(config.unlockTier())) {
            throw new ApiException("该宠物为会员专属，无法使用游戏积分兑换");
        }
        if (totalScore < config.requiredScore()) {
            throw new ApiException("小游戏综合积分不足，还差 " + (config.requiredScore() - totalScore) + " 分");
        }
        try {
            petRepository.redeemSpecies(userId, normalizedCode, totalScore);
        } catch (DuplicateKeyException ignored) {
        }
        return toView(config, userId, totalScore, member, true);
    }

    @Transactional
    public PetProfile updateProfile(Long userId, UpdatePetProfileRequest request) {
        PetProfile current = getOrCreate(userId);
        String speciesCode = normalizeCode(request.speciesCode());
        PetSpeciesConfig config = findEnabledSpecies(speciesCode);
        boolean member = !membershipService.getOverview(userId).free();
        boolean redeemed = petRepository.isSpeciesRedeemed(userId, speciesCode);
        if (!isUnlocked(config, member, redeemed)) {
            throw new ApiException(Boolean.TRUE.equals(config.membershipOnly())
                    ? "该宠物仅限会员领养"
                    : "请先使用小游戏综合积分兑换该宠物");
        }
        petRepository.updateProfile(current.userId(), request.petName().trim(), speciesCode);
        return getOrCreate(userId);
    }

    @Transactional
    public PetInteractionResult interact(Long userId, PetInteractionRequest request) {
        PetProfile profile = getOrCreate(userId);
        String type = request.interactionType().trim().toUpperCase(Locale.ROOT);
        InteractionEffect effect = EFFECTS.get(type);
        if (effect == null) throw new ApiException("互动类型仅支持 PET、FEED、PLAY、REST");
        if ("PLAY".equals(type) && profile.energy() < 10) throw new ApiException("宠物太累了，先让它休息一下吧");
        int experience = profile.experience() + effect.experience;
        petRepository.updateState(userId, experience, 1 + experience / 100,
                clamp(profile.mood() + effect.mood), clamp(profile.hunger() + effect.hunger),
                clamp(profile.energy() + effect.energy), profile.lastDailyCareDate(), LocalDateTime.now());
        return new PetInteractionResult(getOrCreate(userId), effect.message, effect.experience);
    }

    @Transactional
    public PetInteractionResult dailyCare(Long userId) {
        PetProfile profile = getOrCreate(userId);
        LocalDate today = LocalDate.now();
        if (today.equals(profile.lastDailyCareDate())) throw new ApiException("今天已经完成过每日照料了");
        int experience = profile.experience() + 15;
        petRepository.updateState(userId, experience, 1 + experience / 100,
                clamp(profile.mood() + 15), clamp(profile.hunger() + 15), clamp(profile.energy() + 15),
                today, LocalDateTime.now());
        return new PetInteractionResult(getOrCreate(userId), "今日照料完成，三个状态都恢复了一些。", 15);
    }

    public PetSpeciesConfig updateSpecies(String code, UpdatePetSpeciesConfigRequest request) {
        String normalizedCode = normalizeCode(code);
        if (Boolean.TRUE.equals(request.membershipOnly()) != "PREMIUM".equals(request.unlockTier())) {
            throw new ApiException("付费级与会员专属必须同时启用");
        }
        if (petRepository.updateSpecies(normalizedCode, request) == 0) throw new ApiException("宠物形态不存在");
        return petRepository.listSpecies(false).stream().filter(item -> item.speciesCode().equals(normalizedCode))
                .findFirst().orElseThrow(() -> new ApiException("宠物形态更新失败"));
    }

    private PetSpeciesView toView(PetSpeciesConfig config, Long userId, int totalScore, boolean member, boolean redeemed) {
        boolean unlocked = userId != null && isUnlocked(config, member, redeemed);
        boolean redeemable = userId != null && !unlocked && !Boolean.TRUE.equals(config.membershipOnly())
                && !"PREMIUM".equals(config.unlockTier()) && totalScore >= config.requiredScore();
        String hint = unlocked ? (member && !"BASIC".equals(config.unlockTier()) ? "会员已解锁" : redeemed ? "已使用积分兑换" : "基础宠物")
                : Boolean.TRUE.equals(config.membershipOnly()) || "PREMIUM".equals(config.unlockTier()) ? "仅限会员领养"
                : totalScore >= config.requiredScore() ? "已达到兑换条件" : "需要综合积分 " + config.requiredScore();
        return new PetSpeciesView(config.speciesCode(), config.displayName(), config.description(), config.sortOrder(),
                config.unlockTier(), config.requiredScore(), config.membershipOnly(), unlocked, redeemable, redeemed, hint);
    }

    private boolean isUnlocked(PetSpeciesConfig config, boolean member, boolean redeemed) {
        if (Boolean.TRUE.equals(config.membershipOnly()) || "PREMIUM".equals(config.unlockTier())) return member;
        return "BASIC".equals(config.unlockTier()) || member || redeemed;
    }

    private PetSpeciesConfig findEnabledSpecies(String code) {
        return petRepository.findEnabledSpecies(code).orElseThrow(() -> new ApiException("该宠物形态当前不可用"));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private int clamp(int value) { return Math.max(0, Math.min(100, value)); }
    private record InteractionEffect(int experience, int mood, int hunger, int energy, String message) {}
}
