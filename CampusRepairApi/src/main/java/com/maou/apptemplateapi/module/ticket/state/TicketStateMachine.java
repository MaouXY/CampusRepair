package com.maou.apptemplateapi.module.ticket.state;

import com.maou.apptemplateapi.module.ticket.enums.TicketAction;
import com.maou.apptemplateapi.module.ticket.enums.TicketStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class TicketStateMachine {

    /**
     * 进行中状态。
     *
     * <p>刻意不含 {@link TicketStatus#WAITING_MATERIAL}：待料工单虽然还没结束，但维修员此刻无法推进，
     * 若计入活跃工单数，派单评分会给该维修员凭空虚增负载，把新工单推给别人。待料工单用
     * {@link #isMaterialPending(TicketStatus)} 单独识别。
     */
    private static final Set<TicketStatus> ACTIVE_STATUSES = EnumSet.of(
            TicketStatus.PENDING_REVIEW,
            TicketStatus.ASSIGNED,
            TicketStatus.PROCESSING,
            TicketStatus.WAITING_CONFIRM
    );
    private static final Set<TicketStatus> TERMINAL_STATUSES = EnumSet.of(
            TicketStatus.COMPLETED,
            TicketStatus.REJECTED
    );
    /** 待料状态单独成集合：既不算活跃（不占派单负载），也不算超时（SLA 暂停）。 */
    private static final Set<TicketStatus> MATERIAL_PENDING_STATUSES = EnumSet.of(
            TicketStatus.WAITING_MATERIAL
    );
    /** 可督办的状态：待料不在其中——维修员确实在等材料，催他没意义。 */
    private static final Set<TicketStatus> URGEABLE_STATUSES = EnumSet.of(
            TicketStatus.ASSIGNED,
            TicketStatus.PROCESSING,
            TicketStatus.WAITING_CONFIRM
    );
    private static final Map<TicketAction, TransitionRule> TRANSITIONS = buildTransitions();

    private TicketStateMachine() {
    }

    public static TicketStatus parse(String status) {
        if (status == null) {
            throw new IllegalArgumentException("ticket status must not be null");
        }
        return TicketStatus.valueOf(status);
    }

    public static boolean canTransition(TicketStatus fromStatus, TicketStatus toStatus, TicketAction action) {
        if (fromStatus == null) {
            return action == TicketAction.CREATE && toStatus == TicketStatus.PENDING_REVIEW;
        }
        TransitionRule rule = TRANSITIONS.get(action);
        return rule != null && rule.fromStatuses().contains(fromStatus) && rule.toStatus() == toStatus;
    }

    public static Set<TicketStatus> allowedFromStatuses(TicketAction action) {
        TransitionRule rule = TRANSITIONS.get(action);
        return rule == null ? Set.of() : Set.copyOf(rule.fromStatuses());
    }

    public static boolean isUrgeable(TicketStatus status) {
        return URGEABLE_STATUSES.contains(status);
    }

    public static boolean isActive(TicketStatus status) {
        return ACTIVE_STATUSES.contains(status);
    }

    public static boolean isTerminal(TicketStatus status) {
        return TERMINAL_STATUSES.contains(status);
    }

    /** 是否处于「缺料待料」挂起状态（SLA 暂停计时，且不占派单负载）。 */
    public static boolean isMaterialPending(TicketStatus status) {
        return MATERIAL_PENDING_STATUSES.contains(status);
    }

    /** 是否处于仍需维修员推进的状态（活跃 + 待料），用于维修员侧计数与 SLA 恢复判断。 */
    public static boolean isInProgress(TicketStatus status) {
        return ACTIVE_STATUSES.contains(status) || MATERIAL_PENDING_STATUSES.contains(status);
    }

    public static Set<String> activeStatusNames() {
        return statusNames(ACTIVE_STATUSES);
    }

    /** 待料状态的名称集合，用于列表/计数查询。 */
    public static Set<String> materialPendingStatusNames() {
        return statusNames(MATERIAL_PENDING_STATUSES);
    }

    private static Map<TicketAction, TransitionRule> buildTransitions() {
        Map<TicketAction, TransitionRule> transitions = new EnumMap<>(TicketAction.class);
        transitions.put(TicketAction.ASSIGN, new TransitionRule(
                EnumSet.of(TicketStatus.PENDING_REVIEW, TicketStatus.RETURNED),
                TicketStatus.ASSIGNED
        ));
        transitions.put(TicketAction.REJECT, new TransitionRule(
                EnumSet.of(TicketStatus.PENDING_REVIEW, TicketStatus.RETURNED),
                TicketStatus.REJECTED
        ));
        transitions.put(TicketAction.ACCEPT, new TransitionRule(
                EnumSet.of(TicketStatus.ASSIGNED),
                TicketStatus.PROCESSING
        ));
        transitions.put(TicketAction.WORKER_RETURN, new TransitionRule(
                EnumSet.of(TicketStatus.ASSIGNED),
                TicketStatus.RETURNED
        ));
        transitions.put(TicketAction.SUBMIT_RESULT, new TransitionRule(
                EnumSet.of(TicketStatus.PROCESSING),
                TicketStatus.WAITING_CONFIRM
        ));
        transitions.put(TicketAction.EVALUATE, new TransitionRule(
                EnumSet.of(TicketStatus.WAITING_CONFIRM),
                TicketStatus.COMPLETED
        ));
        transitions.put(TicketAction.REQUEST_REWORK, new TransitionRule(
                EnumSet.of(TicketStatus.WAITING_CONFIRM),
                TicketStatus.PROCESSING
        ));
        transitions.put(TicketAction.RESUBMIT, new TransitionRule(
                EnumSet.of(TicketStatus.REJECTED),
                TicketStatus.PENDING_REVIEW
        ));
        transitions.put(TicketAction.REPORT_MATERIAL, new TransitionRule(
                EnumSet.of(TicketStatus.PROCESSING),
                TicketStatus.WAITING_MATERIAL
        ));
        transitions.put(TicketAction.RESUME_MATERIAL, new TransitionRule(
                EnumSet.of(TicketStatus.WAITING_MATERIAL),
                TicketStatus.PROCESSING
        ));
        return Map.copyOf(transitions);
    }

    private static Set<String> statusNames(Set<TicketStatus> statuses) {
        return statuses.stream().map(TicketStatus::name).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private record TransitionRule(Set<TicketStatus> fromStatuses, TicketStatus toStatus) {
    }
}
