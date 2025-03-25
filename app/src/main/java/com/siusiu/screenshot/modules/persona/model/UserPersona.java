// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/model/UserPersona.java
package com.siusiu.screenshot.modules.persona.model;

import java.util.List;
import java.util.Map;

/**
 * 사용자 페르소나 데이터 모델
 */
public class UserPersona {

    private int id;

    // 기본 인구통계학적 정보
    private String ageGroup;
    private String gender;
    private String occupation;
    private List<String> preferredMessengers;
    private String messagingFrequency;

    // 커뮤니케이션 스타일
    private String messageStyle;        // 간결함, 상세함 등
    private String emoticonUsage;       // 이모티콘 사용 빈도
    private List<String> endingPatterns;  // 문장 종료 패턴
    private String formality;           // 존댓말/반말 사용 경향
    private String abbreviationUsage;   // 줄임말 사용 빈도
    private String foreignTermsUsage;   // 외국어 사용 빈도
    private String grammarAttention;    // 맞춤법 주의 정도

    // 성격 및 관심사
    private String socialAttitude;      // 사회적 태도 (외향/내향)
    private String humorUsage;          // 유머 사용 빈도
    private List<String> interestTopics; // 관심 주제
    private List<String> infoSources;    // 정보 소스
    private String conflictResponse;    // 갈등 대응 방식

    // 예시 메시지 응답에서 추출된 특성
    private Map<String, String> exampleResponses;  // 상황별 응답
    private List<String> commonPhrases;  // 자주 사용하는 구문
    private List<String> favoriteEmoticons; // 자주 사용하는 이모티콘

    // LLM 분석을 통해 추출된 페르소나 특성 (JSON 형태로 저장)
    private String personalityTraits;   // 성격 특성 분석 결과
    private String writingPatterns;     // 글쓰기 패턴 분석 결과
    private String responsePatterns;    // 응답 패턴 분석 결과

    // 최종 LLM 프롬프트에 사용할 페르소나 요약
    private String personaSummary;      // 분석된 페르소나 요약

    // 생성 및 업데이트 시간
    private long createdAt;
    private long updatedAt;

    // 기본 생성자
    public UserPersona() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAgeGroup() {
        return ageGroup;
    }

    public void setAgeGroup(String ageGroup) {
        this.ageGroup = ageGroup;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public List<String> getPreferredMessengers() {
        return preferredMessengers;
    }

    public void setPreferredMessengers(List<String> preferredMessengers) {
        this.preferredMessengers = preferredMessengers;
    }

    public String getMessagingFrequency() {
        return messagingFrequency;
    }

    public void setMessagingFrequency(String messagingFrequency) {
        this.messagingFrequency = messagingFrequency;
    }

    public String getMessageStyle() {
        return messageStyle;
    }

    public void setMessageStyle(String messageStyle) {
        this.messageStyle = messageStyle;
    }

    public String getEmoticonUsage() {
        return emoticonUsage;
    }

    public void setEmoticonUsage(String emoticonUsage) {
        this.emoticonUsage = emoticonUsage;
    }

    public List<String> getEndingPatterns() {
        return endingPatterns;
    }

    public void setEndingPatterns(List<String> endingPatterns) {
        this.endingPatterns = endingPatterns;
    }

    public String getFormality() {
        return formality;
    }

    public void setFormality(String formality) {
        this.formality = formality;
    }

    public String getAbbreviationUsage() {
        return abbreviationUsage;
    }

    public void setAbbreviationUsage(String abbreviationUsage) {
        this.abbreviationUsage = abbreviationUsage;
    }

    public String getForeignTermsUsage() {
        return foreignTermsUsage;
    }

    public void setForeignTermsUsage(String foreignTermsUsage) {
        this.foreignTermsUsage = foreignTermsUsage;
    }

    public String getGrammarAttention() {
        return grammarAttention;
    }

    public void setGrammarAttention(String grammarAttention) {
        this.grammarAttention = grammarAttention;
    }

    public String getSocialAttitude() {
        return socialAttitude;
    }

    public void setSocialAttitude(String socialAttitude) {
        this.socialAttitude = socialAttitude;
    }

    public String getHumorUsage() {
        return humorUsage;
    }

    public void setHumorUsage(String humorUsage) {
        this.humorUsage = humorUsage;
    }

    public List<String> getInterestTopics() {
        return interestTopics;
    }

    public void setInterestTopics(List<String> interestTopics) {
        this.interestTopics = interestTopics;
    }

    public List<String> getInfoSources() {
        return infoSources;
    }

    public void setInfoSources(List<String> infoSources) {
        this.infoSources = infoSources;
    }

    public String getConflictResponse() {
        return conflictResponse;
    }

    public void setConflictResponse(String conflictResponse) {
        this.conflictResponse = conflictResponse;
    }

    public Map<String, String> getExampleResponses() {
        return exampleResponses;
    }

    public void setExampleResponses(Map<String, String> exampleResponses) {
        this.exampleResponses = exampleResponses;
    }

    public List<String> getCommonPhrases() {
        return commonPhrases;
    }

    public void setCommonPhrases(List<String> commonPhrases) {
        this.commonPhrases = commonPhrases;
    }

    public List<String> getFavoriteEmoticons() {
        return favoriteEmoticons;
    }

    public void setFavoriteEmoticons(List<String> favoriteEmoticons) {
        this.favoriteEmoticons = favoriteEmoticons;
    }

    public String getPersonalityTraits() {
        return personalityTraits;
    }

    public void setPersonalityTraits(String personalityTraits) {
        this.personalityTraits = personalityTraits;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getWritingPatterns() {
        return writingPatterns;
    }

    public void setWritingPatterns(String writingPatterns) {
        this.writingPatterns = writingPatterns;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getResponsePatterns() {
        return responsePatterns;
    }

    public void setResponsePatterns(String responsePatterns) {
        this.responsePatterns = responsePatterns;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getPersonaSummary() {
        return personaSummary;
    }

    public void setPersonaSummary(String personaSummary) {
        this.personaSummary = personaSummary;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}