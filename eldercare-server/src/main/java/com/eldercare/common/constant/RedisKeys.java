package com.eldercare.common.constant;

/**
 * Redis Key 统一定义，全部以 ec: 为前缀。
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /** 登录 token，state 库 */
    public static final String AUTH_TOKEN = "ec:auth:token:%s";

    /** token 黑名单（jti），state 库 */
    public static final String AUTH_BLACK = "ec:auth:black:%s";

    /** 短信验证码，state 库 */
    public static final String AUTH_SMS = "ec:auth:sms:%s";

    /** 短信发送冷却，state 库 */
    public static final String AUTH_SMS_CD = "ec:auth:sms:cd:%s";

    /** 登录失败计数，state 库 */
    public static final String AUTH_FAIL = "ec:auth:fail:%s";

    /** 老人画像缓存，cache 库 */
    public static final String PROFILE = "ec:profile:%s";

    /** 政策详情缓存，cache 库 */
    public static final String POLICY_DETAIL = "ec:policy:detail:%s";

    /** 政策分类树缓存，cache 库 */
    public static final String POLICY_TREE = "ec:policy:tree";

    /** 热门问答缓存，cache 库 */
    public static final String HOT_QA = "ec:hot:qa:%s";

    /** 热门政策缓存，cache 库 */
    public static final String HOT_POLICY = "ec:hot:policy:%s";

    /** 未读公告数，cache 库 */
    public static final String NOTICE_UNREAD = "ec:notice:unread:%s";

    /** 在线客服集合，state 库 */
    public static final String AGENT_ONLINE = "ec:agent:online";

    /** 客服负载，state 库 */
    public static final String AGENT_LOAD = "ec:agent:load:%s";

    /** 人工排队队列，state 库 */
    public static final String CHAT_QUEUE = "ec:chat:queue";

    /** 用户在线会话标识，state 库 */
    public static final String CHAT_ONLINE_USER = "ec:chat:online:user:%s";

    /** 通用限流，state 库 */
    public static final String LIMIT = "ec:limit:%s:%s";

    /** 分布式锁，state 库 */
    public static final String LOCK = "ec:lock:%s:%s";

    /** 问答统计，cache 库 */
    public static final String STATS_QA = "ec:stats:qa:%s";

    /** 相似问题推荐，cache 库 */
    public static final String SIM_QUESTION = "ec:sim:q:%s";

    public static String authToken(Object userId) {
        return String.format(AUTH_TOKEN, userId);
    }

    public static String authBlack(Object jti) {
        return String.format(AUTH_BLACK, jti);
    }

    public static String authSms(Object phone) {
        return String.format(AUTH_SMS, phone);
    }

    public static String authSmsCd(Object phone) {
        return String.format(AUTH_SMS_CD, phone);
    }

    public static String authFail(Object username) {
        return String.format(AUTH_FAIL, username);
    }

    public static String profile(Object userId) {
        return String.format(PROFILE, userId);
    }

    public static String policyDetail(Object policyId) {
        return String.format(POLICY_DETAIL, policyId);
    }

    public static String policyTree() {
        return POLICY_TREE;
    }

    public static String hotQa(Object categoryId) {
        return String.format(HOT_QA, categoryId);
    }

    public static String hotPolicy(Object province) {
        return String.format(HOT_POLICY, province);
    }

    public static String noticeUnread(Object userId) {
        return String.format(NOTICE_UNREAD, userId);
    }

    public static String agentOnline() {
        return AGENT_ONLINE;
    }

    public static String agentLoad(Object agentId) {
        return String.format(AGENT_LOAD, agentId);
    }

    public static String chatQueue() {
        return CHAT_QUEUE;
    }

    public static String chatOnlineUser(Object userId) {
        return String.format(CHAT_ONLINE_USER, userId);
    }

    public static String limit(Object scene, Object userId) {
        return String.format(LIMIT, scene, userId);
    }

    public static String lock(Object scene, Object key) {
        return String.format(LOCK, scene, key);
    }

    public static String statsQa(Object date) {
        return String.format(STATS_QA, date);
    }

    public static String simQuestion(Object question) {
        return String.format(SIM_QUESTION, question);
    }
}
