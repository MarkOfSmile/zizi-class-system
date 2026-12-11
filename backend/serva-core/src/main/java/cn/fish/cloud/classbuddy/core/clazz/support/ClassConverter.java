package cn.fish.cloud.classbuddy.core.clazz.support;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;

/**
 * 班级对象转换器。
 */
public final class ClassConverter {

    private ClassConverter() {
    }

    /**
     * 班级实体转摘要业务对象。
     *
     * @param entity 班级实体
     * @return 摘要业务对象；入参为空时返回 null
     */
    public static ClassSummaryDTO toSummary(ClassEntity entity) {
        if (entity == null) {
            return null;
        }
        ClassSummaryDTO dto = new ClassSummaryDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setInviteCode(entity.getInviteCode());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    /**
     * 成员实体转业务对象。
     *
     * @param entity 成员实体
     * @return 成员业务对象；入参为空时返回 null
     */
    public static ClassMemberDTO toMember(ClassMemberEntity entity) {
        if (entity == null) {
            return null;
        }
        ClassMemberDTO dto = new ClassMemberDTO();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUserId());
        dto.setDisplayName(entity.getDisplayName());
        dto.setJoined(entity.getJoined() != null && entity.getJoined() == 1);
        dto.setJoinedAt(entity.getJoinedAt());
        return dto;
    }
}
