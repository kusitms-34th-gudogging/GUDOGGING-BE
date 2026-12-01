package com.subscribers.gudogging.domain.subscription.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.subscribers.gudogging.domain.catalog.application.exception.CatalogErrorCode;
import com.subscribers.gudogging.domain.catalog.application.exception.ServiceNotFoundException;
import com.subscribers.gudogging.domain.catalog.domain.entity.Category;
import com.subscribers.gudogging.domain.catalog.domain.entity.ServiceCatalog;
import com.subscribers.gudogging.domain.catalog.domain.service.ServiceCatalogGetService;
import com.subscribers.gudogging.domain.check.domain.entity.CancelReason;
import com.subscribers.gudogging.domain.check.domain.entity.SubscriptionCheck;
import com.subscribers.gudogging.domain.check.domain.entity.CheckDecision;
import com.subscribers.gudogging.domain.check.domain.result.CheckResultStage;
import com.subscribers.gudogging.domain.check.domain.result.CheckScore;
import com.subscribers.gudogging.domain.subscription.application.dto.response.LatestCheckupResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.PastCheckupAverageResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.PastCheckupResponse;
import com.subscribers.gudogging.domain.check.domain.entity.SubscriptionCheckCancelReason;
import com.subscribers.gudogging.domain.check.domain.service.SubscriptionCheckCancelReasonGetService;
import com.subscribers.gudogging.domain.check.domain.service.SubscriptionCheckGetService;
import com.subscribers.gudogging.domain.notification.domain.entity.Notification;
import com.subscribers.gudogging.domain.notification.domain.entity.NotificationType;
import com.subscribers.gudogging.domain.notification.domain.service.NotificationGetService;
import com.subscribers.gudogging.domain.subscription.application.dto.request.ChangeSubscriptionSteadyRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.CreateSubscriptionsRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.DeleteSubscriptionsRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.ReactivateSubscriptionRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.SaveSubscriptionDraftRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.SubscriptionDraftItemRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.SubscriptionItemRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.request.SubscriptionSortType;
import com.subscribers.gudogging.domain.subscription.application.dto.request.UpdateSubscriptionRequest;
import com.subscribers.gudogging.domain.subscription.application.dto.response.CancelGuideResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.ScreenshotAnalysisResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.ScreenshotCandidateResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionBillingResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionCancelResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionCreationResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionDeletionResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionDetailResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionDraftItemResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionDraftResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionDraftSaveResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionListResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionReactivationResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionSteadyResponse;
import com.subscribers.gudogging.domain.subscription.application.dto.response.SubscriptionSummaryResponse;
import com.subscribers.gudogging.domain.subscription.application.exception.DuplicateServiceInRequestException;
import com.subscribers.gudogging.domain.subscription.application.exception.DuplicateSubscriptionException;
import com.subscribers.gudogging.domain.subscription.application.exception.InvalidSubscriptionSortException;
import com.subscribers.gudogging.domain.subscription.application.exception.ScreenshotAnalysisFailedException;
import com.subscribers.gudogging.domain.subscription.application.exception.SubscriptionErrorCode;
import com.subscribers.gudogging.domain.subscription.application.exception.SubscriptionNotActiveException;
import com.subscribers.gudogging.domain.subscription.domain.event.SubscriptionBillingChangedEvent;
import com.subscribers.gudogging.domain.subscription.application.exception.SubscriptionNotFoundException;
import com.subscribers.gudogging.domain.subscription.domain.draft.SubscriptionDraft;
import com.subscribers.gudogging.domain.subscription.domain.draft.SubscriptionDraftItem;
import com.subscribers.gudogging.domain.subscription.domain.draft.SubscriptionDraftStep;
import com.subscribers.gudogging.domain.subscription.domain.entity.BillingCycleUnit;
import com.subscribers.gudogging.domain.subscription.domain.entity.PaymentMethod;
import com.subscribers.gudogging.domain.subscription.domain.entity.RegistrationSource;
import com.subscribers.gudogging.domain.subscription.domain.entity.Subscription;
import com.subscribers.gudogging.domain.subscription.domain.entity.SubscriptionBillingHistory;
import com.subscribers.gudogging.domain.subscription.domain.entity.SubscriptionStatus;
import com.subscribers.gudogging.domain.subscription.domain.screenshot.ScreenshotCandidate;
import com.subscribers.gudogging.domain.subscription.domain.screenshot.ScreenshotImage;
import com.subscribers.gudogging.domain.subscription.domain.screenshot.ScreenshotReviewField;
import com.subscribers.gudogging.domain.subscription.domain.screenshot.SubscriptionScreenshotAnalyzer;
import com.subscribers.gudogging.domain.subscription.domain.service.SubscriptionBillingHistoryCreateService;
import com.subscribers.gudogging.domain.subscription.domain.service.SubscriptionBillingHistoryGetService;
import com.subscribers.gudogging.domain.subscription.domain.service.SubscriptionCreateService;
import com.subscribers.gudogging.domain.subscription.domain.service.SubscriptionDraftService;
import com.subscribers.gudogging.domain.subscription.domain.service.SubscriptionGetService;
import com.subscribers.gudogging.domain.user.application.exception.UserErrorCode;
import com.subscribers.gudogging.domain.user.application.exception.UserNotFoundException;
import com.subscribers.gudogging.domain.user.domain.entity.SocialProvider;
import com.subscribers.gudogging.domain.user.domain.entity.User;
import com.subscribers.gudogging.domain.user.domain.service.UserGetService;
import com.subscribers.gudogging.global.common.exception.ApplicationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
@DisplayName("SubscriptionUseCase")
class SubscriptionUseCaseTest {

    @Mock
    private UserGetService userGetService;

    @Mock
    private ServiceCatalogGetService serviceCatalogGetService;

    @Mock
    private SubscriptionGetService subscriptionGetService;

    @Mock
    private SubscriptionCreateService subscriptionCreateService;

    @Mock
    private SubscriptionBillingHistoryGetService subscriptionBillingHistoryGetService;

    @Mock
    private SubscriptionBillingHistoryCreateService subscriptionBillingHistoryCreateService;

    @Mock
    private SubscriptionCheckGetService subscriptionCheckGetService;

    @Mock
    private SubscriptionCheckCancelReasonGetService subscriptionCheckCancelReasonGetService;

    @Mock
    private NotificationGetService notificationGetService;

    @Mock
    private SubscriptionDraftService subscriptionDraftService;

    @Mock
    private SubscriptionScreenshotAnalyzer subscriptionScreenshotAnalyzer;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private SubscriptionUseCase subscriptionUseCase;

    @Captor
    private ArgumentCaptor<List<Subscription>> subscriptionsCaptor;

    private static ServiceCatalog service(String name, Category category, String logoUrl) {
        ServiceCatalog service = ServiceCatalog.create(name, null, null, category, logoUrl, null, 1);
        // id는 JPA 저장 시 생성되므로, 요청 serviceId와의 매칭 검증을 위해 테스트에서만 지정한다.
        ReflectionTestUtils.setField(service, "id", UUID.randomUUID());
        return service;
    }

    @Nested
    @DisplayName("createSubscriptions")
    class CreateSubscriptions {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate nextBillingDate = LocalDate.now().plusDays(7);

        private final ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT,
            "https://logo.example.com/netflix.png");
        private final ServiceCatalog melon = service("멜론", Category.MUSIC, "https://logo.example.com/melon.png");

        /**
         * createSubscriptions는 @Transactional — 단위 테스트에서도 커밋 후 작업을 등록할 수 있게 동기화를 켠다.
         */
        @BeforeEach
        void initTransactionSynchronization() {
            TransactionSynchronizationManager.initSynchronization();
        }

        @AfterEach
        void clearTransactionSynchronization() {
            TransactionSynchronizationManager.clearSynchronization();
        }

        /**
         * 트랜잭션 커밋 성공 시점을 흉내 내 등록된 커밋 후 작업을 실행한다.
         */
        private void commit() {
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        }

        private SubscriptionItemRequest catalogItem(ServiceCatalog service, String serviceName) {
            return new SubscriptionItemRequest(service.getId(), serviceName, service.getCategory(), 13500, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private SubscriptionItemRequest customItem(String serviceName) {
            return new SubscriptionItemRequest(null, serviceName, Category.ETC, 50000, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private CreateSubscriptionsRequest request(SubscriptionItemRequest... items) {
            return request(RegistrationSource.MANUAL, items);
        }

        private CreateSubscriptionsRequest request(RegistrationSource source, SubscriptionItemRequest... items) {
            return new CreateSubscriptionsRequest(source, List.of(items));
        }

        private void givenUser() {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
        }

        private void givenSaveReturnsArgument() {
            given(subscriptionCreateService.createSubscriptions(any()))
                .willAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        @DisplayName("사전 등록 서비스와 직접 입력 서비스를 함께 등록하면 각각 createFromCatalog/createCustom으로 만들어 한 번에 저장하고, 등록 개수와 함께 요청 순서대로 응답한다")
        void createsCatalogAndCustomSubscriptionsInRequestOrder() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), melon.getId())))
                .willReturn(List.of(melon, netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            givenSaveReturnsArgument();

            // when
            SubscriptionCreationResponse response = subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), customItem("동네 헬스장"), catalogItem(melon, null)));

            // then
            verify(subscriptionCreateService).createSubscriptions(subscriptionsCaptor.capture());
            List<Subscription> saved = subscriptionsCaptor.getValue();
            assertThat(saved).hasSize(3);
            assertThat(saved).extracting(Subscription::getServiceCatalog).containsExactly(netflix, null, melon);
            assertThat(saved).extracting(Subscription::getUser).containsOnly(user);

            assertThat(response.createdCount()).isEqualTo(3);
            assertThat(response.subscriptions()).extracting(SubscriptionResponse::serviceName)
                .containsExactly("넷플릭스", "동네 헬스장", "멜론");
            assertThat(response.subscriptions()).extracting(SubscriptionResponse::logoUrl)
                .containsExactly(netflix.getLogoUrl(), null, melon.getLogoUrl());
        }

        @Test
        @DisplayName("사전 등록 서비스는 serviceName을 services.name 스냅샷으로, logoUrl을 서비스 로고로 응답하며 요청의 serviceName은 무시한다")
        void usesCatalogNameAndLogoForCatalogService() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId()))).willReturn(
                List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            givenSaveReturnsArgument();

            // when
            SubscriptionCreationResponse creation = subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, "내 넷플릭스")));

            // then
            SubscriptionResponse response = creation.subscriptions().getFirst();
            assertThat(response.serviceName()).isEqualTo("넷플릭스");
            assertThat(response.logoUrl()).isEqualTo("https://logo.example.com/netflix.png");
            assertThat(response.amount()).isEqualTo(13500);
            assertThat(response.billingCycleValue()).isEqualTo(1);
            assertThat(response.billingCycleUnit()).isEqualTo(BillingCycleUnit.MONTH);
            assertThat(response.nextBillingDate()).isEqualTo(nextBillingDate);
            assertThat(response.paymentMethod()).isEqualTo(PaymentMethod.WEB_DIRECT);
        }

        @Test
        @DisplayName("저장된 구독은 status = ACTIVE, billingAnchorOn = 요청 nextBillingDate이다")
        void savesActiveManualSubscriptionWithBillingAnchor() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId()))).willReturn(
                List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            givenSaveReturnsArgument();

            // when
            subscriptionUseCase.createSubscriptions(userId, request(catalogItem(netflix, null), customItem("동네 헬스장")));

            // then
            verify(subscriptionCreateService).createSubscriptions(subscriptionsCaptor.capture());
            assertThat(subscriptionsCaptor.getValue()).allSatisfy(subscription -> {
                assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
                assertThat(subscription.getBillingAnchorOn()).isEqualTo(nextBillingDate);
                assertThat(subscription.getCanceledOn()).isNull();
                assertThat(subscription.isSteadyUse()).isFalse();
            });
        }

        @Test
        @DisplayName("registrationSource는 요청 source로 저장한다 (예: SCREENSHOT)")
        void savesRegistrationSourceFromRequest() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId()))).willReturn(
                List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            givenSaveReturnsArgument();

            // when
            subscriptionUseCase.createSubscriptions(userId,
                request(RegistrationSource.SCREENSHOT, catalogItem(netflix, null), customItem("동네 헬스장")));

            // then
            verify(subscriptionCreateService).createSubscriptions(subscriptionsCaptor.capture());
            assertThat(subscriptionsCaptor.getValue()).extracting(Subscription::getRegistrationSource)
                .containsOnly(RegistrationSource.SCREENSHOT);
        }

        @Test
        @DisplayName("직접 입력 서비스만 있으면 서비스 조회 없이 저장하고 logoUrl = null, 이름은 앞뒤 공백을 제거해 응답한다")
        void createsCustomOnlyWithoutServiceLookup() {
            // given
            givenUser();
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            givenSaveReturnsArgument();

            // when
            SubscriptionCreationResponse creation = subscriptionUseCase.createSubscriptions(userId,
                request(customItem("  동네 헬스장  ")));

            // then
            verifyNoInteractions(serviceCatalogGetService);
            verify(subscriptionCreateService).createSubscriptions(subscriptionsCaptor.capture());
            Subscription saved = subscriptionsCaptor.getValue().getFirst();
            assertThat(saved.getServiceCatalog()).isNull();
            assertThat(saved.getCategory()).isEqualTo(Category.ETC);
            SubscriptionResponse response = creation.subscriptions().getFirst();
            assertThat(response.logoUrl()).isNull();
            assertThat(response.serviceName()).isEqualTo("동네 헬스장");
        }

        @Test
        @DisplayName("같은 서비스의 ENDED 구독만 있으면 새 구독으로 등록한다")
        void createsWhenOnlyEndedSubscriptionExists() {
            // given — ACTIVE 서비스 ID 목록에는 ENDED 구독이 포함되지 않는다
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId()))).willReturn(
                List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of(melon.getId()));
            givenSaveReturnsArgument();

            // when
            SubscriptionCreationResponse response = subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null)));

            // then
            assertThat(response.createdCount()).isEqualTo(1);
            verify(subscriptionCreateService).createSubscriptions(subscriptionsCaptor.capture());
            assertThat(subscriptionsCaptor.getValue()).extracting(Subscription::getServiceCatalog)
                .containsExactly(netflix);
        }

        @Test
        @DisplayName("등록이 커밋된 뒤에 회원의 임시저장을 삭제한다")
        void deletesDraftAfterCommit() {
            // given
            givenUser();
            givenSaveReturnsArgument();

            // when
            subscriptionUseCase.createSubscriptions(userId, request(customItem("동네 헬스장")));

            // then — 트랜잭션 안(커밋 전)에서는 지우지 않는다
            verify(subscriptionDraftService, never()).deleteDraft(userId);
            commit();
            verify(subscriptionDraftService).deleteDraft(userId);
        }

        @Test
        @DisplayName("임시저장 삭제가 실패해도 등록 결과는 그대로 반환한다")
        void returnsCreationWhenDraftDeletionFails() {
            // given
            givenUser();
            givenSaveReturnsArgument();
            willThrow(new RedisConnectionFailureException("Redis 연결 실패"))
                .given(subscriptionDraftService).deleteDraft(userId);

            // when
            SubscriptionCreationResponse response = subscriptionUseCase.createSubscriptions(userId,
                request(customItem("동네 헬스장")));

            // then
            assertThat(response.createdCount()).isEqualTo(1);
            assertThatCode(this::commit).doesNotThrowAnyException();
            verify(subscriptionDraftService).deleteDraft(userId);
        }

        @Test
        @DisplayName("이미 구독 중인 서비스가 있어 등록에 실패하면 임시저장을 삭제하지 않는다")
        void keepsDraftWhenCreationFails() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId())))
                .willReturn(List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of(netflix.getId()));

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null))))
                .isInstanceOf(DuplicateSubscriptionException.class);
            verifyNoInteractions(subscriptionDraftService);
        }

        @Test
        @DisplayName("같은 serviceId가 요청에 두 번 있으면 DUPLICATE_SERVICE_IN_REQUEST 예외를 던지고 저장하지 않는다")
        void throwsWhenServiceDuplicatedInRequest() {
            // given
            givenUser();

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), customItem("동네 헬스장"), catalogItem(netflix, null))))
                .isInstanceOf(DuplicateServiceInRequestException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.DUPLICATE_SERVICE_IN_REQUEST);
            verifyNoInteractions(serviceCatalogGetService, subscriptionGetService, subscriptionCreateService);
        }

        @Test
        @DisplayName("없거나 비활성인 serviceId가 있으면 SERVICE_NOT_FOUND 예외를 던지고 저장하지 않는다")
        void throwsWhenServiceNotFound() {
            // given — melon은 비활성이라 조회되지 않음
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), melon.getId())))
                .willReturn(List.of(netflix));

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), catalogItem(melon, null))))
                .isInstanceOf(ServiceNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(CatalogErrorCode.SERVICE_NOT_FOUND);
            verifyNoInteractions(subscriptionCreateService);
        }

        @Test
        @DisplayName("이미 ACTIVE로 구독 중인 서비스가 하나라도 있으면 DUPLICATE_SUBSCRIPTION 예외를 던지고 아무것도 저장하지 않는다")
        void throwsWhenAlreadySubscribed() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), melon.getId())))
                .willReturn(List.of(netflix, melon));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of(melon.getId()));

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), customItem("동네 헬스장"), catalogItem(melon, null))))
                .isInstanceOf(DuplicateSubscriptionException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.DUPLICATE_SUBSCRIPTION);
            verify(subscriptionCreateService, never()).createSubscriptions(any());
        }

        @Test
        @DisplayName("동시 등록으로 중복 조회를 통과했어도 저장할 때 같은 서비스의 ACTIVE 구독과 충돌하면 DUPLICATE_SUBSCRIPTION 예외를 던진다")
        void throwsWhenActiveSubscriptionConflictsOnSave() {
            // given — 다른 요청이 먼저 저장해 DB 고유 제약(uk_subscriptions_user_active_service)에 걸린 상황
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId())))
                .willReturn(List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            given(subscriptionCreateService.createSubscriptions(any()))
                .willThrow(new DuplicateSubscriptionException());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), customItem("동네 헬스장"))))
                .isInstanceOf(DuplicateSubscriptionException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.DUPLICATE_SUBSCRIPTION);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 저장하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null))))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(serviceCatalogGetService, subscriptionGetService, subscriptionCreateService);
        }

        @Test
        @DisplayName("등록하면 회원 ID와 등록한 구독 ID로 결제일 변경 이벤트를 발행한다 (알림 즉시 발송)")
        void publishesBillingChangedEvent() {
            // given
            givenUser();
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId())))
                .willReturn(List.of(netflix));
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            given(subscriptionCreateService.createSubscriptions(any())).willAnswer(invocation -> {
                List<Subscription> subscriptions = invocation.getArgument(0);
                subscriptions.forEach(subscription -> ReflectionTestUtils.setField(subscription, "id",
                    UUID.randomUUID()));
                return subscriptions;
            });

            // when
            subscriptionUseCase.createSubscriptions(userId,
                request(catalogItem(netflix, null), customItem("동네 헬스장")));

            // then
            ArgumentCaptor<SubscriptionBillingChangedEvent> captor =
                ArgumentCaptor.forClass(SubscriptionBillingChangedEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());
            assertThat(captor.getValue().userId()).isEqualTo(userId);
            assertThat(captor.getValue().subscriptionIds()).hasSize(2).doesNotContainNull();
        }
    }

    @Nested
    @DisplayName("saveSubscriptionDraft")
    class SaveSubscriptionDraft {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final UUID netflixId = UUID.randomUUID();
        private final UUID youtubeId = UUID.randomUUID();
        private final LocalDate nextBillingDate = LocalDate.now().plusDays(7);

        @Captor
        private ArgumentCaptor<SubscriptionDraft> draftCaptor;

        private SubscriptionDraftItemRequest completedCatalogItem(UUID serviceId, String serviceName) {
            return new SubscriptionDraftItemRequest(serviceId, serviceName, Category.VIDEO_OTT, 17000, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private SubscriptionDraftItemRequest emptyCatalogItem(UUID serviceId, String serviceName) {
            return new SubscriptionDraftItemRequest(serviceId, serviceName, null, null, null, null, null, null);
        }

        private SubscriptionDraftItemRequest customItem(String serviceName) {
            return new SubscriptionDraftItemRequest(null, serviceName, Category.ETC, 50000, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private SaveSubscriptionDraftRequest request(SubscriptionDraftItemRequest... items) {
            return new SaveSubscriptionDraftRequest(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS, null, List.of(items));
        }

        @Test
        @DisplayName("사전 등록 입력 완료 · 사전 등록 미입력 · 직접 입력 항목을 요청 순서대로 회원 ID · 마지막 화면과 함께 저장하고, 저장 시각을 응답한다")
        void savesDraftItemsInRequestOrder() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));

            // when
            SubscriptionDraftSaveResponse response = subscriptionUseCase.saveSubscriptionDraft(userId,
                request(completedCatalogItem(netflixId, "Netflix"), emptyCatalogItem(youtubeId, "유튜브 프리미엄"),
                    customItem("동네 헬스장")));

            // then
            verify(subscriptionDraftService).saveDraft(draftCaptor.capture());
            SubscriptionDraft saved = draftCaptor.getValue();
            assertThat(saved.userId()).isEqualTo(userId);
            assertThat(saved.lastStep()).isEqualTo(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS);
            assertThat(saved.editingItemIndex()).isNull();
            assertThat(saved.items()).containsExactly(
                SubscriptionDraftItem.of(netflixId, "Netflix", Category.VIDEO_OTT, 17000, 1, BillingCycleUnit.MONTH,
                    nextBillingDate, PaymentMethod.WEB_DIRECT),
                SubscriptionDraftItem.of(youtubeId, "유튜브 프리미엄", null, null, null, null, null, null),
                SubscriptionDraftItem.of(null, "동네 헬스장", Category.ETC, 50000, 1, BillingCycleUnit.MONTH,
                    nextBillingDate, PaymentMethod.WEB_DIRECT));
            assertThat(saved.savedAt()).isNotNull();
            assertThat(response.savedAt()).isEqualTo(saved.savedAt());
        }

        @Test
        @DisplayName("구독 정보 입력 화면(INPUT_SUBSCRIPTION)과 입력 중이던 항목 순번을 함께 저장한다")
        void savesInputStepWithEditingItemIndex() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            SaveSubscriptionDraftRequest request = new SaveSubscriptionDraftRequest(
                SubscriptionDraftStep.INPUT_SUBSCRIPTION, 1,
                List.of(completedCatalogItem(netflixId, "Netflix"), emptyCatalogItem(youtubeId, "유튜브 프리미엄")));

            // when
            subscriptionUseCase.saveSubscriptionDraft(userId, request);

            // then
            verify(subscriptionDraftService).saveDraft(draftCaptor.capture());
            SubscriptionDraft saved = draftCaptor.getValue();
            assertThat(saved.lastStep()).isEqualTo(SubscriptionDraftStep.INPUT_SUBSCRIPTION);
            assertThat(saved.editingItemIndex()).isEqualTo(1);
        }

        @Test
        @DisplayName("저장 시각은 초 단위까지만 저장하고 응답한다")
        void truncatesSavedAtToSeconds() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));

            // when
            SubscriptionDraftSaveResponse response = subscriptionUseCase.saveSubscriptionDraft(userId,
                request(customItem("동네 헬스장")));

            // then
            verify(subscriptionDraftService).saveDraft(draftCaptor.capture());
            LocalDateTime savedAt = draftCaptor.getValue().savedAt();
            assertThat(savedAt).isEqualTo(savedAt.truncatedTo(ChronoUnit.SECONDS));
            assertThat(response.savedAt()).isEqualTo(savedAt);
        }

        @Test
        @DisplayName("서비스명은 앞뒤 공백을 제거해 저장한다")
        void stripsServiceName() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));

            // when
            subscriptionUseCase.saveSubscriptionDraft(userId,
                request(emptyCatalogItem(netflixId, " Netflix "), customItem("  동네 헬스장  ")));

            // then
            verify(subscriptionDraftService).saveDraft(draftCaptor.capture());
            assertThat(draftCaptor.getValue().items()).extracting(SubscriptionDraftItem::serviceName)
                .containsExactly("Netflix", "동네 헬스장");
        }

        @Test
        @DisplayName("같은 serviceId가 두 번 있으면 DUPLICATE_SERVICE_IN_REQUEST 예외를 던지고 저장하지 않는다")
        void throwsWhenServiceDuplicatedInRequest() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.saveSubscriptionDraft(userId,
                request(completedCatalogItem(netflixId, "Netflix"), customItem("동네 헬스장"),
                    emptyCatalogItem(netflixId, "Netflix"))))
                .isInstanceOf(DuplicateServiceInRequestException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.DUPLICATE_SERVICE_IN_REQUEST);
            verifyNoInteractions(subscriptionDraftService);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 저장하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.saveSubscriptionDraft(userId,
                request(customItem("동네 헬스장"))))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionDraftService);
        }
    }

    @Nested
    @DisplayName("getSubscriptionDraft")
    class GetSubscriptionDraft {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDateTime savedAt = LocalDateTime.of(2026, 11, 20, 16, 30);
        private final LocalDate nextBillingDate = LocalDate.of(2026, 12, 1);
        private final ServiceCatalog netflix = service("Netflix", Category.VIDEO_OTT,
            "https://logo.example.com/netflix.png");
        private final ServiceCatalog youtube = service("유튜브 프리미엄", Category.VIDEO_OTT,
            "https://logo.example.com/youtube.png");

        private SubscriptionDraftItem completedItem(ServiceCatalog service) {
            return SubscriptionDraftItem.of(service.getId(), service.getName(), Category.VIDEO_OTT, 17000, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private SubscriptionDraftItem emptyItem(ServiceCatalog service) {
            return SubscriptionDraftItem.of(service.getId(), service.getName(), null, null, null, null, null, null);
        }

        private SubscriptionDraftItem customItem(String serviceName) {
            return SubscriptionDraftItem.of(null, serviceName, Category.ETC, 50000, 1, BillingCycleUnit.MONTH,
                nextBillingDate, PaymentMethod.WEB_DIRECT);
        }

        private SubscriptionDraft draft(SubscriptionDraftStep lastStep, Integer editingItemIndex,
                                        SubscriptionDraftItem... items) {
            return SubscriptionDraft.of(userId, lastStep, editingItemIndex, List.of(items), savedAt);
        }

        @Test
        @DisplayName("임시저장이 있으면 savedAt · lastStep과 사전 등록 입력 완료 · 사전 등록 미입력 · 직접 입력 항목을 저장한 순서대로 반환한다")
        void returnsDraftItemsInSavedOrder() {
            // given
            SubscriptionDraftItem netflixItem = completedItem(netflix);
            SubscriptionDraftItem youtubeItem = emptyItem(youtube);
            SubscriptionDraftItem gymItem = customItem("동네 헬스장");
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.of(
                draft(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS, null, netflixItem, youtubeItem, gymItem)));
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), youtube.getId())))
                .willReturn(List.of(netflix, youtube));

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response.savedAt()).isEqualTo(savedAt);
            assertThat(response.lastStep()).isEqualTo(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS);
            assertThat(response.editingItemIndex()).isNull();
            assertThat(response.items()).containsExactly(
                SubscriptionDraftItemResponse.of(netflixItem, netflix.getLogoUrl()),
                SubscriptionDraftItemResponse.of(youtubeItem, youtube.getLogoUrl()),
                SubscriptionDraftItemResponse.of(gymItem, null));
        }

        @Test
        @DisplayName("사전 등록 서비스 항목은 서비스 로고 URL을, 직접 입력 서비스 항목과 로고가 없는 서비스 항목은 logoUrl null을 반환한다")
        void returnsLogoUrlOnlyForCatalogServicesWithLogo() {
            // given
            ServiceCatalog noLogoService = service("동네 OTT", Category.VIDEO_OTT, null);
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.of(
                draft(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS, null,
                    emptyItem(netflix), emptyItem(noLogoService), customItem("동네 헬스장"))));
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), noLogoService.getId())))
                .willReturn(List.of(netflix, noLogoService));

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response.items()).extracting(SubscriptionDraftItemResponse::logoUrl)
                .containsExactly(netflix.getLogoUrl(), null, null);
        }

        @Test
        @DisplayName("구독 정보 입력 화면에서 중단했으면 INPUT_SUBSCRIPTION과 입력 중이던 항목 순번을 반환한다")
        void returnsInputStepWithEditingItemIndex() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.of(
                draft(SubscriptionDraftStep.INPUT_SUBSCRIPTION, 1, completedItem(netflix), emptyItem(youtube))));
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), youtube.getId())))
                .willReturn(List.of(netflix, youtube));

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response.lastStep()).isEqualTo(SubscriptionDraftStep.INPUT_SUBSCRIPTION);
            assertThat(response.editingItemIndex()).isEqualTo(1);
        }

        @Test
        @DisplayName("임시저장이 없으면 null을 반환하고 서비스를 조회하지 않는다")
        void returnsNullWhenDraftNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.empty());

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response).isNull();
            verifyNoInteractions(serviceCatalogGetService);
        }

        @Test
        @DisplayName("저장 후 비활성 · 삭제되어 조회되지 않는 서비스 항목은 예외 없이 logoUrl null로 반환한다")
        void returnsNullLogoUrlForInactiveService() {
            // given
            SubscriptionDraftItem netflixItem = completedItem(netflix);
            SubscriptionDraftItem youtubeItem = completedItem(youtube);
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.of(
                draft(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS, null, netflixItem, youtubeItem)));
            given(serviceCatalogGetService.findActiveServicesByIds(Set.of(netflix.getId(), youtube.getId())))
                .willReturn(List.of(netflix));

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response.items()).containsExactly(
                SubscriptionDraftItemResponse.of(netflixItem, netflix.getLogoUrl()),
                SubscriptionDraftItemResponse.of(youtubeItem, null));
        }

        @Test
        @DisplayName("직접 입력 항목만 있으면 서비스를 조회하지 않는다")
        void skipsServiceLookupWhenOnlyCustomItems() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionDraftService.findDraft(userId)).willReturn(Optional.of(
                draft(SubscriptionDraftStep.CONFIRM_SUBSCRIPTIONS, null, customItem("동네 헬스장"))));

            // when
            SubscriptionDraftResponse response = subscriptionUseCase.getSubscriptionDraft(userId);

            // then
            assertThat(response.items()).extracting(SubscriptionDraftItemResponse::logoUrl).containsExactly(
                (String) null);
            verifyNoInteractions(serviceCatalogGetService);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 임시저장을 조회하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getSubscriptionDraft(userId))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionDraftService);
        }
    }

    @Nested
    @DisplayName("deleteSubscriptionDraft")
    class DeleteSubscriptionDraft {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");

        @Test
        @DisplayName("회원의 임시저장을 삭제한다")
        void deletesDraftOfUser() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));

            // when
            subscriptionUseCase.deleteSubscriptionDraft(userId);

            // then
            verify(subscriptionDraftService).deleteDraft(userId);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 임시저장을 삭제하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.deleteSubscriptionDraft(userId))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionDraftService);
        }
    }

    @Nested
    @DisplayName("getSubscriptions")
    class GetSubscriptions {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate today = LocalDate.now();

        private Subscription active(String name, int amount, int cycleValue, BillingCycleUnit cycleUnit,
                                    LocalDate billingAnchorOn) {
            Subscription subscription = Subscription.createCustom(user, name, Category.ETC, amount, cycleValue,
                cycleUnit, billingAnchorOn, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            return persisted(subscription, today.minusMonths(1));
        }

        private Subscription ended(String name, int amount, int cycleValue, BillingCycleUnit cycleUnit,
                                   LocalDate billingAnchorOn, LocalDate startedOn, LocalDate canceledOn) {
            Subscription subscription = Subscription.createCustom(user, name, Category.ETC, amount, cycleValue,
                cycleUnit, billingAnchorOn, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            subscription.cancel(canceledOn);
            return persisted(subscription, startedOn);
        }

        // id · createdAt · startedOn은 JPA 저장 시(@PrePersist) 채워지므로 테스트에서만 지정한다.
        private Subscription persisted(Subscription subscription, LocalDate startedOn) {
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(subscription, "createdAt", startedOn.atStartOfDay());
            ReflectionTestUtils.setField(subscription, "startedOn", startedOn);
            return subscription;
        }

        private void givenSubscriptions(Subscription... subscriptions) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscriptions(user)).willReturn(List.of(subscriptions));
        }

        private List<String> namesOf(SubscriptionListResponse response) {
            return response.subscriptions().stream().map(SubscriptionSummaryResponse::serviceName).toList();
        }

        private Map<String, SubscriptionSummaryResponse> byName(SubscriptionListResponse response) {
            return response.subscriptions().stream()
                .collect(Collectors.toMap(SubscriptionSummaryResponse::serviceName, Function.identity()));
        }

        @Test
        @DisplayName("status · sort가 없으면 구독 중 탭을 다음 결제일 순으로 반환하고, 두 탭 개수와 구독 중 월 환산 합계를 함께 반환한다")
        void returnsActiveTabByDefault() {
            // given
            Subscription later = active("유튜브 프리미엄", 14900, 1, BillingCycleUnit.MONTH, today.plusDays(10));
            Subscription sooner = active("넷플릭스", 13500, 1, BillingCycleUnit.MONTH, today.plusDays(3));
            Subscription canceled = ended("왓챠", 7900, 1, BillingCycleUnit.MONTH,
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 16));
            givenSubscriptions(later, sooner, canceled);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then
            assertThat(namesOf(response)).containsExactly("넷플릭스", "유튜브 프리미엄");
            assertThat(response.count()).isEqualTo(2);
            assertThat(response.activeCount()).isEqualTo(2);
            assertThat(response.endedCount()).isEqualTo(1);
            assertThat(response.monthlyTotal()).isEqualTo(13500 + 14900);
            SubscriptionSummaryResponse first = response.subscriptions().getFirst();
            assertThat(first.nextBillingDate()).isEqualTo(today.plusDays(3));
            assertThat(first.dDay()).isEqualTo(3);
            assertThat(first.canceledAt()).isNull();
            assertThat(first.totalPaidAmount()).isNull();
            verifyNoInteractions(subscriptionBillingHistoryGetService);  // 구독 중 탭은 총 지출이 없어 이력을 조회하지 않는다
        }

        @Test
        @DisplayName("구독 중 탭은 다음 결제일 오름차순, 같으면 금액 높은 순으로 정렬한다")
        void sortsActiveByNextBillingDateThenAmount() {
            // given
            Subscription cheap = active("저가", 5000, 1, BillingCycleUnit.MONTH, today.plusDays(5));
            Subscription expensive = active("고가", 15000, 1, BillingCycleUnit.MONTH, today.plusDays(5));
            Subscription soonest = active("가장 먼저", 1000, 1, BillingCycleUnit.MONTH, today.plusDays(2));
            givenSubscriptions(cheap, expensive, soonest);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ACTIVE, SubscriptionSortType.NEXT_BILLING_DATE);

            // then
            assertThat(namesOf(response)).containsExactly("가장 먼저", "고가", "저가");
        }

        @Test
        @DisplayName("구독 종료 탭(sort 없음)은 해지일 최근 순으로 정렬하고 월 환산 합계를 '절약' 금액으로 반환한다")
        void sortsEndedByCanceledDateAndReturnsSaving() {
            // given
            LocalDate anchor = LocalDate.of(2026, 1, 15);
            LocalDate startedOn = LocalDate.of(2026, 1, 1);
            Subscription oldest = ended("오래전 해지", 9000, 1, BillingCycleUnit.MONTH, anchor, startedOn,
                LocalDate.of(2026, 10, 1));
            Subscription recentCheap = ended("최근 해지 저가", 10000, 1, BillingCycleUnit.MONTH, anchor, startedOn,
                LocalDate.of(2026, 11, 1));
            Subscription recentExpensive = ended("최근 해지 고가", 30000, 1, BillingCycleUnit.MONTH, anchor, startedOn,
                LocalDate.of(2026, 11, 1));
            Subscription stillActive = active("구독 중", 5000, 1, BillingCycleUnit.MONTH, today.plusDays(1));
            givenSubscriptions(oldest, recentCheap, recentExpensive, stillActive);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, null);

            // then
            assertThat(namesOf(response)).containsExactly("최근 해지 고가", "최근 해지 저가", "오래전 해지");
            assertThat(response.count()).isEqualTo(3);
            assertThat(response.activeCount()).isEqualTo(1);
            assertThat(response.endedCount()).isEqualTo(3);
            assertThat(response.monthlyTotal()).isEqualTo(9000 + 10000 + 30000);
        }

        @Test
        @DisplayName("AMOUNT_DESC면 구독 중은 결제 금액, 구독 종료는 월 환산 금액이 높은 순으로 정렬한다")
        void sortsByAmountDescPerTab() {
            // given
            Subscription activeSmall = active("구독 중 소액", 10000, 1, BillingCycleUnit.MONTH, today.plusDays(1));
            Subscription activeLarge = active("구독 중 고액", 30000, 1, BillingCycleUnit.MONTH, today.plusDays(20));
            // 연 120,000원(월 10,000원) vs 월 20,000원 — 결제 금액은 연 구독이 크지만 월 환산은 월 구독이 크다
            Subscription endedYearly = ended("연 구독", 120000, 1, BillingCycleUnit.YEAR,
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 1));
            Subscription endedMonthly = ended("월 구독", 20000, 1, BillingCycleUnit.MONTH,
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 1));
            givenSubscriptions(activeSmall, activeLarge, endedYearly, endedMonthly);

            // when
            SubscriptionListResponse activeResponse = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ACTIVE, SubscriptionSortType.AMOUNT_DESC);
            SubscriptionListResponse endedResponse = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, SubscriptionSortType.AMOUNT_DESC);

            // then
            assertThat(namesOf(activeResponse)).containsExactly("구독 중 고액", "구독 중 소액");
            assertThat(namesOf(endedResponse)).containsExactly("월 구독", "연 구독");
        }

        @Test
        @DisplayName("등록할 때 한 주기보다 먼 다음 결제일을 입력했으면 그 날짜를 다음 결제일로 반환한다")
        void returnsRequestedNextBillingDateBeyondOneCycle() {
            // given — 1개월 전 등록, 무료 체험 등으로 다음 결제일을 2개월 뒤로 입력한 월 구독
            LocalDate firstBillingOn = today.plusMonths(2);
            Subscription trial = active("무료 체험", 17000, 1, BillingCycleUnit.MONTH, firstBillingOn);
            givenSubscriptions(trial);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then — 입력한 날짜 이전(1개월 뒤)은 결제일이 아니다
            assertThat(response.subscriptions().getFirst().nextBillingDate()).isEqualTo(firstBillingOn);
        }

        @Test
        @DisplayName("기준일이 지난 구독은 오늘 이후 첫 결제일과 D-n을 반환하고, 오늘이 결제일이면 D-0이다")
        void returnsNextBillingDateFromPastAnchor() {
            // given — 매주 결제: 기준일 10일 전 → 다음 결제일은 4일 뒤, 기준일 14일 전 → 오늘
            Subscription fourDaysLeft = active("4일 남음", 5000, 1, BillingCycleUnit.WEEK, today.minusDays(10));
            Subscription billingToday = active("오늘 결제", 5000, 1, BillingCycleUnit.WEEK, today.minusDays(14));
            givenSubscriptions(fourDaysLeft, billingToday);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then
            Map<String, SubscriptionSummaryResponse> responses = byName(response);
            assertThat(responses.get("4일 남음").nextBillingDate()).isEqualTo(today.plusDays(4));
            assertThat(responses.get("4일 남음").dDay()).isEqualTo(4);
            assertThat(responses.get("오늘 결제").nextBillingDate()).isEqualTo(today);
            assertThat(responses.get("오늘 결제").dDay()).isZero();
            assertThat(namesOf(response)).containsExactly("오늘 결제", "4일 남음");
        }

        @Test
        @DisplayName("월말 기준일(1월 31일) 매월 구독은 2월 말일, 3월 31일 순으로 결제일을 계산한다")
        void keepsMonthEndBillingDate() {
            // given — 결제일 1/31 → 2/28 → 3/31. 3/28로 밀렸다면 3/30 해지 구독도 3번 결제로 계산된다
            LocalDate anchor = LocalDate.of(2026, 1, 31);
            LocalDate startedOn = LocalDate.of(2026, 1, 1);
            Subscription canceledBeforeMonthEnd = ended("3월 30일 해지", 10000, 1, BillingCycleUnit.MONTH, anchor,
                startedOn, LocalDate.of(2026, 3, 30));
            Subscription canceledOnMonthEnd = ended("3월 31일 해지", 10000, 1, BillingCycleUnit.MONTH, anchor,
                startedOn, LocalDate.of(2026, 3, 31));
            givenSubscriptions(canceledBeforeMonthEnd, canceledOnMonthEnd);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, null);

            // then
            Map<String, SubscriptionSummaryResponse> responses = byName(response);
            assertThat(responses.get("3월 30일 해지").totalPaidAmount()).isEqualTo(20000);
            assertThat(responses.get("3월 31일 해지").totalPaidAmount()).isEqualTo(30000);
        }

        @Test
        @DisplayName("결제 주기별(DAY · WEEK · MONTH n · YEAR) 월 환산 금액을 원 단위 반올림해 합산한다")
        void convertsMonthlyAmountPerBillingCycle() {
            // given
            Subscription daily = active("매일", 1000, 1, BillingCycleUnit.DAY, today.plusDays(1));
            Subscription weekly = active("매주", 10000, 1, BillingCycleUnit.WEEK, today.plusDays(1));
            Subscription quarterly = active("3개월", 30000, 3, BillingCycleUnit.MONTH, today.plusDays(1));
            Subscription yearly = active("매년", 100000, 1, BillingCycleUnit.YEAR, today.plusDays(1));
            givenSubscriptions(daily, weekly, quarterly, yearly);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then
            Map<String, SubscriptionSummaryResponse> responses = byName(response);
            assertThat(responses.get("매일").monthlyAmount()).isEqualTo(30417);    // 1,000 × 365 / 12 = 30,416.67
            assertThat(responses.get("매주").monthlyAmount()).isEqualTo(43333);    // 10,000 × 52 / 12 = 43,333.33
            assertThat(responses.get("3개월").monthlyAmount()).isEqualTo(10000);   // 30,000 / 3
            assertThat(responses.get("매년").monthlyAmount()).isEqualTo(8333);     // 100,000 / 12 = 8,333.33
            assertThat(response.monthlyTotal()).isEqualTo(30417 + 43333 + 10000 + 8333);
        }

        @Test
        @DisplayName("월 환산 금액 · 합계 · 총 지출이 int 범위를 넘어도 목록 조회에 성공하고 long 금액으로 반환한다")
        void returnsAmountsBeyondIntRange() {
            // given — 매일 1억 원 → 월 환산 3,041,666,667원 (int 최대 2,147,483,647 초과)
            Subscription daily = active("매일 1억", 100_000_000, 1, BillingCycleUnit.DAY, today.plusDays(1));
            Subscription monthly = active("매월 20억", 2_000_000_000, 1, BillingCycleUnit.MONTH, today.plusDays(1));
            // 결제일 1/10, 2/10, 3/10, 4/10 → 4번 × 20억 = 80억
            Subscription canceled = ended("종료 20억", 2_000_000_000, 1, BillingCycleUnit.MONTH,
                LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 10), LocalDate.of(2026, 4, 10));
            givenSubscriptions(daily, monthly, canceled);

            // when
            SubscriptionListResponse activeTab = subscriptionUseCase.getSubscriptions(userId, null, null);
            SubscriptionListResponse endedTab = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, null);

            // then
            assertThat(byName(activeTab).get("매일 1억").monthlyAmount()).isEqualTo(3_041_666_667L);
            assertThat(activeTab.monthlyTotal()).isEqualTo(3_041_666_667L + 2_000_000_000L);
            assertThat(endedTab.subscriptions().getFirst().totalPaidAmount()).isEqualTo(8_000_000_000L);
        }

        @Test
        @DisplayName("구독 종료 항목은 해지일과 등록일부터 해지일까지(양끝 포함) 결제 횟수 × 금액을 총 지출로 반환하고 다음 결제일 · D-n은 null이다")
        void returnsTotalPaidAmountForEnded() {
            // given — 결제일 1/10, 2/10, 3/10, 4/10 (등록일 1/10 · 해지일 4/10 포함) → 4번
            Subscription canceled = ended("왓챠", 13500, 1, BillingCycleUnit.MONTH, LocalDate.of(2026, 1, 10),
                LocalDate.of(2026, 1, 10), LocalDate.of(2026, 4, 10));
            givenSubscriptions(canceled);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, null);

            // then
            SubscriptionSummaryResponse item = response.subscriptions().getFirst();
            assertThat(item.canceledAt()).isEqualTo(LocalDate.of(2026, 4, 10));
            assertThat(item.totalPaidAmount()).isEqualTo(4 * 13500);
            assertThat(item.nextBillingDate()).isNull();
            assertThat(item.dDay()).isNull();
        }

        @Test
        @DisplayName("직접 입력 서비스는 logoUrl을 null로 반환한다")
        void returnsNullLogoForCustomService() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            Subscription catalogSubscription = persisted(Subscription.createFromCatalog(user, netflix,
                Category.VIDEO_OTT, 13500, 1, BillingCycleUnit.MONTH, today.plusDays(1), PaymentMethod.APP_STORE,
                RegistrationSource.MANUAL), today.minusMonths(1));
            Subscription customSubscription = active("동네 헬스장", 50000, 1, BillingCycleUnit.MONTH,
                today.plusDays(2));
            givenSubscriptions(catalogSubscription, customSubscription);

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then
            Map<String, SubscriptionSummaryResponse> responses = byName(response);
            assertThat(responses.get("넷플릭스").logoUrl()).isEqualTo("https://logo.example.com/netflix.png");
            assertThat(responses.get("동네 헬스장").logoUrl()).isNull();
        }

        @Test
        @DisplayName("구독 종료 항목의 총 지출은 결제 조건 이력의 수정 전 결제를 그때 금액으로 더한다")
        void includesBillingHistoryInTotalPaidAmount() {
            // given — 1/15 · 2/15에 7,900원 결제 후 3/3에 매월 10일 9,900원으로 수정, 4/10 해지
            Subscription canceled = Subscription.createCustom(user, "왓챠", Category.ETC, 7900, 1,
                BillingCycleUnit.MONTH, LocalDate.of(2026, 1, 15), PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            SubscriptionBillingHistory billingHistory = canceled.updatePaymentInfo(Category.ETC, 9900, 1,
                    BillingCycleUnit.MONTH, LocalDate.of(2026, 3, 10), PaymentMethod.WEB_DIRECT, LocalDate.of(2026, 3, 3))
                .orElseThrow();
            canceled.cancel(LocalDate.of(2026, 4, 10));
            persisted(canceled, LocalDate.of(2026, 1, 1));
            givenSubscriptions(canceled);
            given(subscriptionBillingHistoryGetService.findBillingHistoriesBySubscriptions(List.of(canceled)))
                .willReturn(List.of(billingHistory));

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, null);

            // then — 수정 전 2번(1/15 · 2/15) × 7,900 + 수정 후 2번(3/10 · 4/10) × 9,900
            assertThat(response.subscriptions().getFirst().totalPaidAmount()).isEqualTo(7900 * 2 + 9900 * 2);
        }

        @Test
        @DisplayName("구독이 없으면 개수 0, 합계 0, 빈 목록을 반환한다")
        void returnsEmptyWhenNoSubscriptions() {
            // given
            givenSubscriptions();

            // when
            SubscriptionListResponse response = subscriptionUseCase.getSubscriptions(userId, null, null);

            // then
            assertThat(response.count()).isZero();
            assertThat(response.activeCount()).isZero();
            assertThat(response.endedCount()).isZero();
            assertThat(response.monthlyTotal()).isZero();
            assertThat(response.subscriptions()).isEmpty();
        }

        @Test
        @DisplayName("구독 중 탭에 CANCELED_AT, 구독 종료 탭에 NEXT_BILLING_DATE 정렬을 요청하면 INVALID_SUBSCRIPTION_SORT 예외를 던진다")
        void throwsWhenSortDoesNotMatchStatus() {
            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ACTIVE, SubscriptionSortType.CANCELED_AT))
                .isInstanceOf(InvalidSubscriptionSortException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.INVALID_SUBSCRIPTION_SORT);
            assertThatThrownBy(() -> subscriptionUseCase.getSubscriptions(userId,
                SubscriptionStatus.ENDED, SubscriptionSortType.NEXT_BILLING_DATE))
                .isInstanceOf(InvalidSubscriptionSortException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.INVALID_SUBSCRIPTION_SORT);
            verifyNoInteractions(userGetService, subscriptionGetService);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던진다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getSubscriptions(userId, null, null))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }
    }

    @Nested
    @DisplayName("getSubscription")
    class GetSubscription {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate today = LocalDate.now();

        // 구독 종료 픽스처: 2026-01-01 등록, 매월 15일 결제, 2026-10-16 해지 → 1/15 ~ 10/15 결제 10회
        private final LocalDate endedAnchor = LocalDate.of(2026, 1, 15);
        private final LocalDate endedStartedOn = LocalDate.of(2026, 1, 1);
        private final LocalDate endedCanceledOn = LocalDate.of(2026, 10, 16);

        // 점검 평균 기간 시작 — 이번 달 포함 최근 3개월의 첫날 (두 달 전 1일 00:00)
        private final LocalDateTime periodFrom = today.withDayOfMonth(1).minusMonths(2).atStartOfDay();

        private Subscription activeFromCatalog(ServiceCatalog service, LocalDate billingAnchorOn,
                                               LocalDate startedOn) {
            Subscription subscription = Subscription.createFromCatalog(user, service, service.getCategory(), 13500,
                1, BillingCycleUnit.MONTH, billingAnchorOn, PaymentMethod.APP_STORE, RegistrationSource.MANUAL);
            return persisted(subscription, startedOn);
        }

        private Subscription endedCustom() {
            Subscription subscription = Subscription.createCustom(user, "왓챠", Category.VIDEO_OTT, 7900, 1,
                BillingCycleUnit.MONTH, endedAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            subscription.cancel(endedCanceledOn);
            return persisted(subscription, endedStartedOn);
        }

        // id · createdAt · startedOn은 JPA 저장 시(@PrePersist) 채워지므로 테스트에서만 지정한다.
        private Subscription persisted(Subscription subscription, LocalDate startedOn) {
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(subscription, "createdAt", startedOn.atStartOfDay());
            ReflectionTestUtils.setField(subscription, "startedOn", startedOn);
            return subscription;
        }

        private void givenSubscription(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
        }

        @Test
        @DisplayName("구독 중이면 결제 금액 · 연 환산 · 다음 결제일 · D-n · 구독 시작일 · 지금까지 결제 횟수와 금액을 반환하고 해지일은 null이다")
        void returnsActiveSubscriptionDetail() {
            // given — 2개월 전 등록 때 다음 결제일을 5일 뒤로 입력한 월 구독 → 결제일 2번 지남
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            LocalDate startedOn = today.minusMonths(2);
            LocalDate firstBillingOn = startedOn.plusDays(5);
            LocalDate nextBillingOn = firstBillingOn.plusMonths(2);
            Subscription subscription = activeFromCatalog(netflix, firstBillingOn, startedOn);
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.subscriptionId()).isEqualTo(subscription.getId());
            assertThat(response.status()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(response.serviceName()).isEqualTo("넷플릭스");
            assertThat(response.logoUrl()).isEqualTo("https://logo.example.com/netflix.png");
            assertThat(response.category()).isEqualTo(Category.VIDEO_OTT);
            assertThat(response.amount()).isEqualTo(13500);
            assertThat(response.billingCycleValue()).isEqualTo(1);
            assertThat(response.billingCycleUnit()).isEqualTo(BillingCycleUnit.MONTH);
            assertThat(response.paymentMethod()).isEqualTo(PaymentMethod.APP_STORE);
            assertThat(response.isSteady()).isFalse();
            assertThat(response.yearlyAmount()).isEqualTo(13500 * 12);
            assertThat(response.nextBillingDate()).isEqualTo(nextBillingOn);
            assertThat(response.dDay()).isEqualTo((int) ChronoUnit.DAYS.between(today, nextBillingOn));
            assertThat(response.startedAt()).isEqualTo(startedOn);
            assertThat(response.paidCount()).isEqualTo(2);
            assertThat(response.totalPaidAmount()).isEqualTo(13500 * 2);
            assertThat(response.canceledAt()).isNull();
        }

        @Test
        @DisplayName("구독 종료면 해지일 · 해지일까지 결제 금액을 반환하고 다음 결제일 · D-n은 null이다")
        void returnsEndedSubscriptionDetail() {
            // given
            Subscription subscription = endedCustom();
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.status()).isEqualTo(SubscriptionStatus.ENDED);
            assertThat(response.canceledAt()).isEqualTo(endedCanceledOn);
            assertThat(response.paidCount()).isEqualTo(10);
            assertThat(response.totalPaidAmount()).isEqualTo(7900 * 10);
            assertThat(response.nextBillingDate()).isNull();
            assertThat(response.dDay()).isNull();
        }

        @Test
        @DisplayName("baseDate를 주면 그 날짜 이후 첫 결제일과, 등록일 ~ 해지일 범위로 판단한 상태를 반환한다")
        void calculatesWithBaseDate() {
            // given — 구독 종료 구독의 이용 기간(1/1 ~ 10/16) 안의 날짜
            Subscription subscription = endedCustom();
            givenSubscription(subscription);
            LocalDate baseDate = LocalDate.of(2026, 6, 20);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), baseDate);

            // then — 지금까지 결제 횟수 · 금액은 baseDate와 무관하게 해지일까지
            assertThat(response.status()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(response.nextBillingDate()).isEqualTo(LocalDate.of(2026, 7, 15));
            assertThat(response.dDay()).isEqualTo(25);
            assertThat(response.canceledAt()).isEqualTo(endedCanceledOn);
            assertThat(response.paidCount()).isEqualTo(10);
            assertThat(response.totalPaidAmount()).isEqualTo(7900 * 10);
        }

        @Test
        @DisplayName("결제 조건 이력이 있으면 수정 전 결제를 그때 금액으로 더하고, 수정일 전 baseDate는 수정 전 조건의 결제일을 다음 결제일로 반환한다")
        void includesBillingHistory() {
            // given — 1/1 등록, 매월 15일 7,900원(1/15 · 2/15 결제) → 3/3에 매월 10일 9,900원으로 수정 → 10/16 해지
            Subscription subscription = Subscription.createCustom(user, "왓챠", Category.VIDEO_OTT, 7900, 1,
                BillingCycleUnit.MONTH, endedAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            SubscriptionBillingHistory billingHistory = subscription.updatePaymentInfo(Category.VIDEO_OTT, 9900, 1,
                    BillingCycleUnit.MONTH, LocalDate.of(2026, 3, 10), PaymentMethod.WEB_DIRECT, LocalDate.of(2026, 3, 3))
                .orElseThrow();
            subscription.cancel(endedCanceledOn);
            persisted(subscription, endedStartedOn);
            givenSubscription(subscription);
            given(subscriptionBillingHistoryGetService.findBillingHistoriesBySubscriptions(List.of(subscription)))
                .willReturn(List.of(billingHistory));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), LocalDate.of(2026, 2, 10));

            // then — 수정 전 2번(1/15 · 2/15) × 7,900 + 수정 후 8번(3/10 ~ 10/10) × 9,900
            assertThat(response.amount()).isEqualTo(9900);
            assertThat(response.paidCount()).isEqualTo(10);
            assertThat(response.totalPaidAmount()).isEqualTo(7900 * 2 + 9900 * 8);
            assertThat(response.nextBillingDate()).isEqualTo(LocalDate.of(2026, 2, 15));
        }

        @Test
        @DisplayName("baseDate가 등록일 이전이면 구독 중이어도 ENDED 상태로 반환한다")
        void returnsEndedWhenBaseDateBeforeStart() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            LocalDate startedOn = today.minusMonths(2);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), startedOn);
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), startedOn.minusDays(1));

            // then
            assertThat(response.status()).isEqualTo(SubscriptionStatus.ENDED);
        }

        @Test
        @DisplayName("등록할 때 한 주기보다 먼 다음 결제일을 입력했으면 그 날짜를 다음 결제일로 반환하고 그 전 날짜는 결제 횟수에 세지 않는다")
        void excludesBillingDatesBeforeRequestedNextBillingDate() {
            // given — 2개월 전 등록 때 다음 결제일을 3개월 뒤(오늘 기준 1개월 뒤)로 입력한 월 구독 → 아직 결제한 적 없음
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            LocalDate firstBillingOn = today.plusMonths(1);
            Subscription subscription = activeFromCatalog(netflix, firstBillingOn, today.minusMonths(2));
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.nextBillingDate()).isEqualTo(firstBillingOn);
            assertThat(response.paidCount()).isZero();
            assertThat(response.totalPaidAmount()).isZero();
        }

        @Test
        @DisplayName("직접 입력 서비스는 logoUrl을 null로 반환한다")
        void returnsNullLogoForCustomService() {
            // given
            Subscription subscription = endedCustom();
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.serviceName()).isEqualTo("왓챠");
            assertThat(response.logoUrl()).isNull();
        }

        @Test
        @DisplayName("연 환산 금액 · 지금까지 결제 금액이 int 범위를 넘어도 상세 조회에 성공하고 long 금액으로 반환한다")
        void returnsDetailAmountsBeyondIntRange() {
            // given — 매월 20억 원, 1/15 ~ 10/15 결제 10번
            Subscription subscription = Subscription.createCustom(user, "고액 구독", Category.ETC, 2_000_000_000, 1,
                BillingCycleUnit.MONTH, endedAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            subscription.cancel(endedCanceledOn);
            persisted(subscription, endedStartedOn);
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.yearlyAmount()).isEqualTo(24_000_000_000L);
            assertThat(response.paidCount()).isEqualTo(10);
            assertThat(response.totalPaidAmount()).isEqualTo(20_000_000_000L);
        }

        @Test
        @DisplayName("점검 기록이 없으면 latestCheckup · pastCheckupAverage는 null, pastCheckups는 빈 목록이고 해지 이유를 조회하지 않는다")
        void returnsEmptyCheckupFields() {
            // given
            Subscription subscription = endedCustom();
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.latestCheckup()).isNull();
            assertThat(response.pastCheckups()).isEmpty();
            assertThat(response.pastCheckupAverage()).isNull();
            verifyNoInteractions(subscriptionCheckCancelReasonGetService);
        }

        private SubscriptionCheck check(Subscription subscription, Category category, int usageScore,
                                        int satisfactionScore, int planScore, LocalDateTime createdAt) {
            int scorePercent = CheckScore.percentOf(usageScore, satisfactionScore, planScore);
            SubscriptionCheck check = SubscriptionCheck.create(subscription, today, category, usageScore,
                satisfactionScore, planScore, scorePercent, CheckResultStage.of(scorePercent), null);
            ReflectionTestUtils.setField(check, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(check, "createdAt", createdAt);
            return check;
        }

        private void givenChecks(Subscription subscription, SubscriptionCheck latestCheck,
                                 List<SubscriptionCheck> recentChecks) {
            given(subscriptionCheckGetService.findLatestCheck(subscription)).willReturn(
                Optional.ofNullable(latestCheck));
            given(subscriptionCheckGetService.findChecksCreatedSince(subscription, periodFrom)).willReturn(
                recentChecks);
        }

        @Test
        @DisplayName("가장 최근 점검의 점검 ID · 점검일 · 결정 · 점검 당시 카테고리 선택지 문구 · 단계 · 활용도 · 메모 · 해지 이유 선택지(K-90 순서) · 직접 입력 해지 이유를 latestCheckup으로 반환한다")
        void returnsLatestCheckup() {
            // given — 해지한 왓챠의 마지막 점검: 1 · 1 · 1점 → 0%, 해지 결정 + 선택지 2개(저장 순서와 K-90 순서가 다름) + 직접 입력 이유
            Subscription subscription = endedCustom();
            givenSubscription(subscription);
            LocalDateTime checkedAt = endedCanceledOn.minusDays(13).atTime(20, 30);
            SubscriptionCheck latest = SubscriptionCheck.create(subscription, endedCanceledOn, Category.VIDEO_OTT,
                1, 1, 1, 0, CheckResultStage.CANCEL_RECOMMENDED, "시즌 끝남");
            ReflectionTestUtils.setField(latest, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(latest, "createdAt", checkedAt);
            latest.cancel("보고 싶던 작품을 다 봐서 해지했어요.", checkedAt.plusMinutes(1));
            givenChecks(subscription, latest, List.of());
            given(subscriptionCheckCancelReasonGetService.findCancelReasonsByChecks(List.of(latest))).willReturn(
                List.of(
                    SubscriptionCheckCancelReason.create(latest, CancelReason.CUSTOM),
                    SubscriptionCheckCancelReason.create(latest, CancelReason.RARELY_USED)));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            LatestCheckupResponse latestCheckup = response.latestCheckup();
            assertThat(latestCheckup.checkupId()).isEqualTo(latest.getId());
            assertThat(latestCheckup.checkedAt()).isEqualTo(checkedAt.toLocalDate());
            assertThat(latestCheckup.decision()).isEqualTo(CheckDecision.CANCEL);
            assertThat(latestCheckup.usageAnswer()).isEqualTo("안 봤어요");
            assertThat(latestCheckup.satisfactionAnswer()).isEqualTo("많이 아까워요");
            assertThat(latestCheckup.planAnswer()).isEqualTo("안 쓸 거예요");
            assertThat(latestCheckup.stage()).isEqualTo(CheckResultStage.CANCEL_RECOMMENDED);
            assertThat(latestCheckup.score()).isZero();
            assertThat(latestCheckup.memo()).isEqualTo("시즌 끝남");
            assertThat(latestCheckup.cancelReasons()).containsExactly(CancelReason.RARELY_USED, CancelReason.CUSTOM);
            assertThat(latestCheckup.cancelReasonText()).isEqualTo("보고 싶던 작품을 다 봐서 해지했어요.");
            assertThat(response.checkedThisCycle()).isFalse();
        }

        @Test
        @DisplayName("구독 중이고 최근 점검이 이번 결제 주기 점검이면 checkedThisCycle은 true, 지난 주기 점검이면 false다")
        void returnsCheckedThisCycle() {
            // given — 다음 결제일이 5일 뒤인 월 구독
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            LocalDate nextBillingOn = today.plusDays(5);
            Subscription subscription = activeFromCatalog(netflix, nextBillingOn, today.minusMonths(2));
            givenSubscription(subscription);
            SubscriptionCheck thisCycle = SubscriptionCheck.create(subscription, nextBillingOn, Category.VIDEO_OTT,
                4, 4, 5, 87, CheckResultStage.KEEP_RECOMMENDED, null);
            ReflectionTestUtils.setField(thisCycle, "createdAt", today.atStartOfDay());
            SubscriptionCheck lastCycle = SubscriptionCheck.create(subscription, nextBillingOn.minusMonths(1),
                Category.VIDEO_OTT, 4, 4, 5, 87, CheckResultStage.KEEP_RECOMMENDED, null);
            ReflectionTestUtils.setField(lastCycle, "createdAt", today.minusMonths(1).atStartOfDay());
            given(subscriptionCheckGetService.findChecksCreatedSince(subscription, periodFrom)).willReturn(List.of());
            given(subscriptionCheckGetService.findLatestCheck(subscription))
                .willReturn(Optional.of(thisCycle), Optional.of(lastCycle));

            // when
            SubscriptionDetailResponse checked = subscriptionUseCase.getSubscription(userId, subscription.getId(),
                null);
            SubscriptionDetailResponse notChecked = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(checked.checkedThisCycle()).isTrue();
            assertThat(notChecked.checkedThisCycle()).isFalse();
        }

        @Test
        @DisplayName("해지 이유를 선택지로만 고르고 직접 입력하지 않았으면 cancelReasons만 담고 cancelReasonText는 null이다")
        void returnsCancelReasonsWithoutText() {
            // given — K-90에서 '구독료가 부담돼요'만 고르고 해지
            Subscription subscription = endedCustom();
            givenSubscription(subscription);
            SubscriptionCheck latest = check(subscription, Category.VIDEO_OTT, 2, 2, 2,
                endedCanceledOn.minusDays(3).atStartOfDay());
            latest.cancel(null, endedCanceledOn.minusDays(3).atTime(9, 0));
            givenChecks(subscription, latest, List.of());
            given(subscriptionCheckCancelReasonGetService.findCancelReasonsByChecks(List.of(latest)))
                .willReturn(List.of(SubscriptionCheckCancelReason.create(latest, CancelReason.PRICE_BURDEN)));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.latestCheckup().cancelReasons()).containsExactly(CancelReason.PRICE_BURDEN);
            assertThat(response.latestCheckup().cancelReasonText()).isNull();
        }

        @Test
        @DisplayName("평균 기간 점검이 1건이면 pastCheckupAverage는 그 기록의 응답 문구 · 활용도 · 단계 그대로이고, 기간은 두 달 전 1일 ~ 오늘이다")
        void returnsSingleCheckAsAverage() {
            // given — 4 · 4 · 5점 → 84% 유지 추천
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck only = check(subscription, Category.VIDEO_OTT, 4, 4, 5, today.atStartOfDay());
            givenChecks(subscription, only, List.of(only));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            PastCheckupAverageResponse average = response.pastCheckupAverage();
            assertThat(average.periodFrom()).isEqualTo(periodFrom.toLocalDate());
            assertThat(average.periodTo()).isEqualTo(today);
            assertThat(average.usageAnswer()).isEqualTo("6~10편");
            assertThat(average.satisfactionAnswer()).isEqualTo("구독료만큼 가치 있어요");
            assertThat(average.planAnswer()).isEqualTo("꼭 계속 쓸 거예요");
            assertThat(average.score()).isEqualTo(84);
            assertThat(average.stage()).isEqualTo(CheckResultStage.KEEP_RECOMMENDED);
        }

        @Test
        @DisplayName("평균 기간 점검이 여러 건이면 문항별 평균을 반올림한 점수의 문구와, 소수 평균으로 계산한 활용도 · 단계를 반환한다")
        void returnsAverageOfChecks() {
            // given — (4, 4, 5) · (3, 3, 4) → 평균 3.5 · 3.5 · 4.5 → 문구 4 · 4 · 5점, 활용도 (2.5×40 + 2.5×25 + 3.5×35) / 4 = 71.25 → 71%
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck newer = check(subscription, Category.VIDEO_OTT, 4, 4, 5, periodFrom.plusDays(40));
            SubscriptionCheck older = check(subscription, Category.VIDEO_OTT, 3, 3, 4, periodFrom);
            givenChecks(subscription, newer, List.of(newer, older));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            PastCheckupAverageResponse average = response.pastCheckupAverage();
            assertThat(average.usageAnswer()).isEqualTo("6~10편");
            assertThat(average.satisfactionAnswer()).isEqualTo("구독료만큼 가치 있어요");
            assertThat(average.planAnswer()).isEqualTo("꼭 계속 쓸 거예요");
            assertThat(average.score()).isEqualTo(71);
            assertThat(average.stage()).isEqualTo(CheckResultStage.KEEP_CONSIDER);
        }

        @Test
        @DisplayName("평균 기간 점검을 최신순 그대로 pastCheckups로 반환한다")
        void returnsPastCheckupsInOrder() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck newer = check(subscription, Category.VIDEO_OTT, 4, 4, 5, periodFrom.plusDays(40));
            newer.keep(periodFrom.plusDays(40));
            SubscriptionCheck older = check(subscription, Category.VIDEO_OTT, 3, 3, 4, periodFrom);
            givenChecks(subscription, newer, List.of(newer, older));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.pastCheckups())
                .extracting(PastCheckupResponse::checkedAt, PastCheckupResponse::usageAnswer,
                    PastCheckupResponse::satisfactionAnswer, PastCheckupResponse::planAnswer,
                    PastCheckupResponse::decision)
                .containsExactly(
                    tuple(periodFrom.plusDays(40).toLocalDate(), "6~10편", "구독료만큼 가치 있어요", "꼭 계속 쓸 거예요",
                        CheckDecision.KEEP),
                    tuple(periodFrom.toLocalDate(), "3~5편", "보통이에요", "아마 계속 쓸 것 같아요", null));
        }

        @Test
        @DisplayName("반올림한 계획 평균이 1이면 활용도를 59%로 제한한다")
        void capsAveragePercentWhenPlanRoundsToLowest() {
            // given — (5, 5, 1) × 2 · (5, 5, 2) → 계획 평균 1.33 → 1점, 활용도 (12×40 + 12×25 + 1×35) / 12 = 67.9 → 68% → 59%
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            List<SubscriptionCheck> checks = List.of(
                check(subscription, Category.VIDEO_OTT, 5, 5, 1, periodFrom.plusDays(2)),
                check(subscription, Category.VIDEO_OTT, 5, 5, 1, periodFrom.plusDays(1)),
                check(subscription, Category.VIDEO_OTT, 5, 5, 2, periodFrom));
            givenChecks(subscription, checks.getFirst(), checks);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            PastCheckupAverageResponse average = response.pastCheckupAverage();
            assertThat(average.planAnswer()).isEqualTo("안 쓸 거예요");
            assertThat(average.score()).isEqualTo(59);
            assertThat(average.stage()).isEqualTo(CheckResultStage.CANCEL_CONSIDER);
        }

        @Test
        @DisplayName("평균 기간에 카테고리가 다른 점검이 섞여 있으면 이용도 평균 문구는 가장 최근 점검의 카테고리 선택지로 반환한다")
        void usesLatestCategoryForAverageUsageAnswer() {
            // given — 최근 점검은 음악(3점 = '주 1~2일'), 이전 점검은 영상 · OTT(3점 = '3~5편')
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck newer = check(subscription, Category.MUSIC, 3, 3, 3, periodFrom.plusDays(1));
            SubscriptionCheck older = check(subscription, Category.VIDEO_OTT, 3, 3, 3, periodFrom);
            givenChecks(subscription, newer, List.of(newer, older));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.pastCheckupAverage().usageAnswer()).isEqualTo("주 1~2일");
            assertThat(response.pastCheckups())
                .extracting(PastCheckupResponse::usageAnswer)
                .containsExactly("주 1~2일", "3~5편");
        }

        @Test
        @DisplayName("유지/해지를 고르지 않은 점검은 decision을 null로 반환한다")
        void returnsNullDecisionWhenNotDecided() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck undecided = check(subscription, Category.VIDEO_OTT, 3, 3, 3, today.atStartOfDay());
            givenChecks(subscription, undecided, List.of(undecided));

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.latestCheckup().decision()).isNull();
            assertThat(response.pastCheckups().getFirst().decision()).isNull();
        }

        @Test
        @DisplayName("평균 기간 조회는 baseDate와 무관하게 오늘이 속한 달의 두 달 전 1일 00:00부터 한다")
        void queriesAveragePeriodFromTodayRegardlessOfBaseDate() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), today.minusMonths(5));

            // then
            verify(subscriptionCheckGetService).findChecksCreatedSince(subscription, periodFrom);
            assertThat(response.pastCheckupAverage()).isNull();
        }

        @Test
        @DisplayName("평균 기간 밖 점검만 있으면 latestCheckup은 그 점검, pastCheckups는 빈 목록, pastCheckupAverage는 null이다")
        void returnsLatestOnlyWhenNoCheckInPeriod() {
            // given
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, null);
            Subscription subscription = activeFromCatalog(netflix, today.plusDays(5), today.minusMonths(6));
            givenSubscription(subscription);
            SubscriptionCheck old = check(subscription, Category.VIDEO_OTT, 4, 4, 5, periodFrom.minusSeconds(1));
            givenChecks(subscription, old, List.of());

            // when
            SubscriptionDetailResponse response = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.latestCheckup().checkupId()).isEqualTo(old.getId());
            assertThat(response.pastCheckups()).isEmpty();
            assertThat(response.pastCheckupAverage()).isNull();
        }

        @Test
        @DisplayName("없거나 다른 회원의 구독이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getSubscription(userId, subscriptionId, null))
                .isInstanceOf(SubscriptionNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던진다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getSubscription(userId, UUID.randomUUID(), null))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }
    }

    @Nested
    @DisplayName("updateSubscription")
    class UpdateSubscription {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate today = LocalDate.now();
        private final LocalDate originalAnchor = today.plusDays(3);

        private Subscription catalogSubscription() {
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            Subscription subscription = Subscription.createFromCatalog(user, netflix, Category.VIDEO_OTT, 13500, 1,
                BillingCycleUnit.MONTH, originalAnchor, PaymentMethod.APP_STORE, RegistrationSource.MANUAL);
            return persisted(subscription);
        }

        private Subscription customSubscription(String name) {
            Subscription subscription = Subscription.createCustom(user, name, Category.ETC, 5000, 1,
                BillingCycleUnit.MONTH, originalAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            return persisted(subscription);
        }

        // id는 JPA 저장 시 생성되므로 요청 ID와의 매칭을 위해 테스트에서만 지정한다.
        private Subscription persisted(Subscription subscription) {
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        // billingAnchorOn에 등록해 그날부터 결제해 온 사전 등록 서비스 구독
        private Subscription paidSubscription(int amount, BillingCycleUnit cycleUnit, LocalDate billingAnchorOn) {
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            Subscription subscription = persisted(Subscription.createFromCatalog(user, netflix, Category.VIDEO_OTT,
                amount, 1, cycleUnit, billingAnchorOn, PaymentMethod.APP_STORE, RegistrationSource.MANUAL));
            ReflectionTestUtils.setField(subscription, "createdAt", billingAnchorOn.atStartOfDay());
            ReflectionTestUtils.setField(subscription, "startedOn", billingAnchorOn);
            return subscription;
        }

        // 저장한 결제 조건 이력을 이후 상세 조회에서 그대로 돌려준다.
        private List<SubscriptionBillingHistory> givenSavedBillingHistoriesReturned() {
            List<SubscriptionBillingHistory> savedBillingHistories = new ArrayList<>();
            given(subscriptionBillingHistoryCreateService.createBillingHistory(any())).willAnswer(invocation -> {
                savedBillingHistories.add(invocation.getArgument(0));
                return invocation.getArgument(0);
            });
            given(subscriptionBillingHistoryGetService.findBillingHistoriesBySubscriptions(any()))
                .willReturn(savedBillingHistories);
            return savedBillingHistories;
        }

        // 연 1회 120,000원 → 월 환산 10,000원 → 연 환산 120,000원
        private UpdateSubscriptionRequest request(String serviceName) {
            return new UpdateSubscriptionRequest(serviceName, Category.PRODUCTIVITY_AI, 120000, 1,
                BillingCycleUnit.YEAR, today.plusDays(10), PaymentMethod.GOOGLE_PLAY);
        }

        private void givenSubscription(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
        }

        @Test
        @DisplayName("구독 중이면 카테고리 · 금액 · 결제 주기 · 결제한 곳을 바꾸고 다음 결제일을 결제 기준일로 저장한 뒤 재계산한 연 환산 · 다음 결제일을 반환하며, 결제한 적 없는 조건은 이력을 남기지 않는다")
        void updatesPaymentInfo() {
            // given
            Subscription subscription = catalogSubscription();
            givenSubscription(subscription);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request(null));

            // then
            assertThat(subscription.getCategory()).isEqualTo(Category.PRODUCTIVITY_AI);
            assertThat(subscription.getAmount()).isEqualTo(120000);
            assertThat(subscription.getBillingCycleValue()).isEqualTo(1);
            assertThat(subscription.getBillingCycleUnit()).isEqualTo(BillingCycleUnit.YEAR);
            assertThat(subscription.getBillingAnchorOn()).isEqualTo(today.plusDays(10));
            assertThat(subscription.getPaymentMethod()).isEqualTo(PaymentMethod.GOOGLE_PLAY);
            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(response.subscriptionId()).isEqualTo(subscription.getId());
            assertThat(response.yearlyAmount()).isEqualTo(120000);
            assertThat(response.nextBillingDate()).isEqualTo(today.plusDays(10));
            verify(subscriptionBillingHistoryCreateService, never()).createBillingHistory(any());
        }

        @Test
        @DisplayName("직접 입력 서비스는 요청한 서비스명을 앞뒤 공백을 제거해 저장한다")
        void updatesCustomNameStripped() {
            // given
            Subscription subscription = customSubscription("헬스장");
            givenSubscription(subscription);

            // when
            subscriptionUseCase.updateSubscription(userId, subscription.getId(), request("  동네 헬스장  "));

            // then
            assertThat(subscription.getName()).isEqualTo("동네 헬스장");
        }

        @Test
        @DisplayName("직접 입력 서비스에 서비스명을 보내지 않으면 기존 이름을 유지한다")
        void keepsCustomNameWhenNull() {
            // given
            Subscription subscription = customSubscription("헬스장");
            givenSubscription(subscription);

            // when
            subscriptionUseCase.updateSubscription(userId, subscription.getId(), request(null));

            // then
            assertThat(subscription.getName()).isEqualTo("헬스장");
            assertThat(subscription.getAmount()).isEqualTo(120000);
        }

        @Test
        @DisplayName("연 환산 금액이 int 범위를 넘어도 수정에 성공하고 long 금액으로 반환한다")
        void returnsYearlyAmountBeyondIntRange() {
            // given — 매월 2억 원 → 연 환산 24억 원 (int 최대 2,147,483,647 초과)
            Subscription subscription = catalogSubscription();
            givenSubscription(subscription);
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.ETC, 200_000_000, 1,
                BillingCycleUnit.MONTH, today.plusDays(10), PaymentMethod.WEB_DIRECT);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request);

            // then
            assertThat(subscription.getAmount()).isEqualTo(200_000_000);
            assertThat(response.yearlyAmount()).isEqualTo(2_400_000_000L);
        }

        @Test
        @DisplayName("다음 결제일을 한 주기보다 먼 날짜로 수정하면 요청한 날짜를 반환하고, 상세도 같은 날짜와 수정 전 결제 횟수를 유지한다")
        void keepsRequestedNextBillingDateAndPaidHistory() {
            // given — 27일 전 등록한 매주 10,000원 구독(27 · 20 · 13 · 6일 전 결제, 다음 결제일 1일 뒤)을 다음 결제일 3주 뒤로 수정
            Subscription subscription = paidSubscription(10000, BillingCycleUnit.WEEK, today.minusDays(27));
            givenSubscription(subscription);
            givenSavedBillingHistoriesReturned();
            LocalDate requestedNextBillingDate = today.plusWeeks(3);
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.ETC, 10000, 1,
                BillingCycleUnit.WEEK, requestedNextBillingDate, PaymentMethod.WEB_DIRECT);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request);
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then — 수정 전 조건의 1일 뒤와, 수정한 오늘 ~ 3주 뒤 사이(1주 뒤 · 2주 뒤)는 결제일이 아니고,
            //        오늘 이전 결제일(27 · 20 · 13 · 6일 전)은 수정 전 기록으로 유지한다
            assertThat(response.nextBillingDate()).isEqualTo(requestedNextBillingDate);
            assertThat(detail.nextBillingDate()).isEqualTo(requestedNextBillingDate);
            assertThat(detail.paidCount()).isEqualTo(4);
        }

        @Test
        @DisplayName("결제한 뒤 다음 결제일과 금액을 수정하면, 상세는 수정 전 결제를 그때 금액으로 유지하고 요청한 날짜를 다음 결제일로 반환한다")
        void keepsPaymentBeforeUpdate() {
            // given — 16일 전 등록, 2일 전(예: 12/1) 13,500원 결제한 월 구독을 오늘(12/3) 다음 결제일 7일 뒤(12/10) · 17,000원으로 수정
            ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT, "https://logo.example.com/netflix.png");
            Subscription subscription = persisted(Subscription.createFromCatalog(user, netflix, Category.VIDEO_OTT,
                13500, 1, BillingCycleUnit.MONTH, today.minusDays(2), PaymentMethod.APP_STORE,
                RegistrationSource.MANUAL));
            ReflectionTestUtils.setField(subscription, "createdAt", today.minusDays(16).atStartOfDay());
            ReflectionTestUtils.setField(subscription, "startedOn", today.minusDays(16));
            givenSubscription(subscription);
            List<SubscriptionBillingHistory> savedBillingHistories = givenSavedBillingHistoriesReturned();
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.VIDEO_OTT, 17000, 1,
                BillingCycleUnit.MONTH, today.plusDays(7), PaymentMethod.APP_STORE);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request);
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.nextBillingDate()).isEqualTo(today.plusDays(7));
            assertThat(detail.nextBillingDate()).isEqualTo(today.plusDays(7));
            assertThat(detail.paidCount()).isEqualTo(1);
            assertThat(detail.totalPaidAmount()).isEqualTo(13500);
            assertThat(savedBillingHistories).singleElement().satisfies(billingHistory -> {
                assertThat(billingHistory.getSubscription()).isSameAs(subscription);
                assertThat(billingHistory.getAmount()).isEqualTo(13500);
                assertThat(billingHistory.getBillingCycleValue()).isEqualTo(1);
                assertThat(billingHistory.getBillingCycleUnit()).isEqualTo(BillingCycleUnit.MONTH);
                assertThat(billingHistory.getBillingAnchorOn()).isEqualTo(today.minusDays(2));
                assertThat(billingHistory.getEndedOn()).isEqualTo(today);
            });
        }

        @Test
        @DisplayName("결제일 당일에 다음 결제일을 뒤로 미루면 오늘 결제를 수정 전 조건으로 세고, 다음 결제일은 요청한 날짜로 반환한다")
        void countsTodayPaymentWhenPostponedOnBillingDay() {
            // given — 1주 전 등록한 매주 10,000원 구독(1주 전 · 오늘 결제)을 오늘 다음 결제일 10일 뒤 · 12,000원으로 수정
            Subscription subscription = paidSubscription(10000, BillingCycleUnit.WEEK, today.minusWeeks(1));
            givenSubscription(subscription);
            givenSavedBillingHistoriesReturned();
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.VIDEO_OTT, 12000, 1,
                BillingCycleUnit.WEEK, today.plusDays(10), PaymentMethod.APP_STORE);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request);
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then
            assertThat(response.nextBillingDate()).isEqualTo(today.plusDays(10));
            assertThat(detail.nextBillingDate()).isEqualTo(today.plusDays(10));
            assertThat(detail.dDay()).isEqualTo(10);
            assertThat(detail.paidCount()).isEqualTo(2);
            assertThat(detail.totalPaidAmount()).isEqualTo(10000 * 2);
        }

        @Test
        @DisplayName("결제일 당일에 다음 결제일을 오늘로 두고 금액을 바꾸면 오늘 결제를 새 금액으로 한 번만 센다")
        void countsTodayPaymentOnceWithNewAmount() {
            // given — 1주 전 등록한 매주 10,000원 구독(1주 전 · 오늘 결제)을 오늘 12,000원 · 다음 결제일 오늘로 수정
            Subscription subscription = paidSubscription(10000, BillingCycleUnit.WEEK, today.minusWeeks(1));
            givenSubscription(subscription);
            List<SubscriptionBillingHistory> savedBillingHistories = givenSavedBillingHistoriesReturned();
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.VIDEO_OTT, 12000, 1,
                BillingCycleUnit.WEEK, today, PaymentMethod.APP_STORE);

            // when
            subscriptionUseCase.updateSubscription(userId, subscription.getId(), request);
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId,
                subscription.getId(), null);

            // then — 1주 전 10,000원(수정 전 조건) + 오늘 12,000원(새 조건)
            assertThat(savedBillingHistories).hasSize(1);
            assertThat(detail.nextBillingDate()).isEqualTo(today);
            assertThat(detail.paidCount()).isEqualTo(2);
            assertThat(detail.totalPaidAmount()).isEqualTo(10000 + 12000);
        }

        @Test
        @DisplayName("결제 금액 · 주기 · 다음 결제일을 그대로 두고 카테고리 · 결제한 곳만 바꾸면 결제 기준일을 유지하고 결제 조건 이력을 남기지 않는다")
        void keepsBillingAnchorWhenBillingUnchanged() {
            // given — 기준일이 지난 월 구독. 수정 화면은 지금 다음 결제일을 그대로 보낸다
            LocalDate billingAnchorOn = today.minusMonths(1).minusDays(3);
            Subscription subscription = paidSubscription(13500, BillingCycleUnit.MONTH, billingAnchorOn);
            givenSubscription(subscription);
            LocalDate nextBillingDate = subscription.nextBillingOn(today);
            UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(null, Category.ETC, 13500, 1,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.GOOGLE_PLAY);

            // when
            SubscriptionBillingResponse response = subscriptionUseCase.updateSubscription(userId,
                subscription.getId(), request);

            // then
            assertThat(subscription.getCategory()).isEqualTo(Category.ETC);
            assertThat(subscription.getPaymentMethod()).isEqualTo(PaymentMethod.GOOGLE_PLAY);
            assertThat(subscription.getBillingAnchorOn()).isEqualTo(billingAnchorOn);
            assertThat(response.nextBillingDate()).isEqualTo(nextBillingDate);
            verify(subscriptionBillingHistoryCreateService, never()).createBillingHistory(any());
        }

        @Test
        @DisplayName("사전 등록 서비스는 요청한 서비스명을 무시하고 서비스명 스냅샷을 유지한다")
        void ignoresServiceNameForCatalogService() {
            // given
            Subscription subscription = catalogSubscription();
            givenSubscription(subscription);

            // when
            subscriptionUseCase.updateSubscription(userId, subscription.getId(), request("다른 이름"));

            // then
            assertThat(subscription.getName()).isEqualTo("넷플릭스");
            assertThat(subscription.getAmount()).isEqualTo(120000);
        }

        @Test
        @DisplayName("구독 종료된 구독이면 SUBSCRIPTION_NOT_ACTIVE 예외를 던지고 값을 바꾸지 않는다")
        void throwsWhenSubscriptionEnded() {
            // given
            Subscription subscription = customSubscription("헬스장");
            subscription.cancel(today.minusDays(1));
            givenSubscription(subscription);

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.updateSubscription(userId, subscription.getId(),
                request("동네 헬스장")))
                .isInstanceOf(SubscriptionNotActiveException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_ACTIVE);
            assertThat(subscription.getName()).isEqualTo("헬스장");
            assertThat(subscription.getAmount()).isEqualTo(5000);
            assertThat(subscription.getBillingAnchorOn()).isEqualTo(originalAnchor);
        }

        @Test
        @DisplayName("없거나 다른 회원의 구독이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.updateSubscription(userId, subscriptionId, request(null)))
                .isInstanceOf(SubscriptionNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던진다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.updateSubscription(userId, UUID.randomUUID(),
                request(null)))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }

        @Test
        @DisplayName("수정하면 회원 ID와 구독 ID로 결제일 변경 이벤트를 발행한다 (알림 즉시 발송)")
        void publishesBillingChangedEvent() {
            // given
            Subscription subscription = catalogSubscription();
            givenSubscription(subscription);

            // when
            subscriptionUseCase.updateSubscription(userId, subscription.getId(), request(null));

            // then
            verify(eventPublisher).publishEvent(
                new SubscriptionBillingChangedEvent(userId, List.of(subscription.getId())));
        }

        @Test
        @DisplayName("구독 종료된 구독이라 수정하지 못하면 이벤트를 발행하지 않는다")
        void doesNotPublishEventWhenNotActive() {
            // given
            Subscription subscription = customSubscription("헬스장");
            subscription.cancel(today.minusDays(1));
            givenSubscription(subscription);

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.updateSubscription(userId, subscription.getId(),
                request(null)))
                .isInstanceOf(SubscriptionNotActiveException.class);
            verify(eventPublisher, never()).publishEvent(any(SubscriptionBillingChangedEvent.class));
        }
    }

    @Nested
    @DisplayName("deleteSubscriptions")
    class DeleteSubscriptions {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate billingOn = LocalDate.of(2026, 12, 1);

        private Subscription subscription(String name) {
            Subscription subscription = Subscription.createCustom(user, name, Category.ETC, 10000, 1,
                BillingCycleUnit.MONTH, billingOn, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            // id는 JPA 저장 시 생성되므로, 요청 ID와의 매칭 검증을 위해 테스트에서만 지정한다.
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        private SubscriptionCheck check(Subscription subscription) {
            return SubscriptionCheck.create(subscription, billingOn, Category.ETC, 3, 3, 3, 50,
                CheckResultStage.CANCEL_CONSIDER, null);
        }

        private Notification notification(Subscription subscription) {
            return Notification.create(user, subscription, NotificationType.BILLING_REMINDER, billingOn,
                "결제 1일 전", subscription.getName() + " 결제 예정", LocalDateTime.of(2026, 11, 30, 9, 0));
        }

        private DeleteSubscriptionsRequest request(UUID... subscriptionIds) {
            return new DeleteSubscriptionsRequest(List.of(subscriptionIds));
        }

        private void givenUser() {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
        }

        @Test
        @DisplayName("선택한 구독과 그 점검 기록 · 해지 이유 · 알림 · 결제 조건 이력을 모두 Soft Delete 하고 삭제 개수를 반환한다")
        void softDeletesSubscriptionsWithRelatedData() {
            // given
            Subscription netflix = subscription("넷플릭스");
            Subscription melon = subscription("멜론");
            SubscriptionCheck netflixCheck = check(netflix);
            SubscriptionCheckCancelReason cancelReason = SubscriptionCheckCancelReason.create(netflixCheck,
                CancelReason.PRICE_BURDEN);
            Notification melonNotification = notification(melon);
            SubscriptionBillingHistory netflixBillingHistory = SubscriptionBillingHistory.create(netflix, 10000, 1,
                BillingCycleUnit.MONTH, billingOn, billingOn.plusDays(2));
            givenUser();
            given(subscriptionGetService.findSubscriptionsByIds(user, Set.of(netflix.getId(), melon.getId())))
                .willReturn(List.of(netflix, melon));
            given(subscriptionCheckGetService.findChecksBySubscriptions(List.of(netflix, melon)))
                .willReturn(List.of(netflixCheck));
            given(subscriptionCheckCancelReasonGetService.findCancelReasonsByChecks(List.of(netflixCheck)))
                .willReturn(List.of(cancelReason));
            given(notificationGetService.findNotificationsBySubscriptions(List.of(netflix, melon)))
                .willReturn(List.of(melonNotification));
            given(subscriptionBillingHistoryGetService.findBillingHistoriesBySubscriptions(List.of(netflix, melon)))
                .willReturn(List.of(netflixBillingHistory));

            // when
            SubscriptionDeletionResponse response = subscriptionUseCase.deleteSubscriptions(userId,
                request(netflix.getId(), melon.getId()));

            // then
            assertThat(response.deletedCount()).isEqualTo(2);
            assertThat(List.of(netflix, melon)).allMatch(Subscription::isDeleted);
            assertThat(netflixCheck.isDeleted()).isTrue();
            assertThat(cancelReason.isDeleted()).isTrue();
            assertThat(melonNotification.isDeleted()).isTrue();
            assertThat(netflixBillingHistory.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("구독 종료(ENDED) 구독도 삭제한다")
        void deletesEndedSubscription() {
            // given
            Subscription watcha = subscription("왓챠");
            watcha.cancel(LocalDate.of(2026, 10, 16));
            givenUser();
            given(subscriptionGetService.findSubscriptionsByIds(user, Set.of(watcha.getId())))
                .willReturn(List.of(watcha));
            given(subscriptionCheckGetService.findChecksBySubscriptions(List.of(watcha))).willReturn(List.of());
            given(notificationGetService.findNotificationsBySubscriptions(List.of(watcha))).willReturn(List.of());

            // when
            SubscriptionDeletionResponse response = subscriptionUseCase.deleteSubscriptions(userId,
                request(watcha.getId()));

            // then
            assertThat(response.deletedCount()).isEqualTo(1);
            assertThat(watcha.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("점검 기록이 없으면 해지 이유를 조회하지 않고 구독과 알림만 삭제한다")
        void skipsCancelReasonsWhenNoChecks() {
            // given
            Subscription netflix = subscription("넷플릭스");
            Notification netflixNotification = notification(netflix);
            givenUser();
            given(subscriptionGetService.findSubscriptionsByIds(user, Set.of(netflix.getId())))
                .willReturn(List.of(netflix));
            given(subscriptionCheckGetService.findChecksBySubscriptions(List.of(netflix))).willReturn(List.of());
            given(notificationGetService.findNotificationsBySubscriptions(List.of(netflix)))
                .willReturn(List.of(netflixNotification));

            // when
            subscriptionUseCase.deleteSubscriptions(userId, request(netflix.getId()));

            // then
            verifyNoInteractions(subscriptionCheckCancelReasonGetService);
            assertThat(netflix.isDeleted()).isTrue();
            assertThat(netflixNotification.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("요청에 같은 ID가 여러 번 있어도 한 번만 조회해 삭제하고 삭제 개수는 중복을 제외한다")
        void deduplicatesRequestedIds() {
            // given
            Subscription netflix = subscription("넷플릭스");
            givenUser();
            given(subscriptionGetService.findSubscriptionsByIds(user, Set.of(netflix.getId())))
                .willReturn(List.of(netflix));
            given(subscriptionCheckGetService.findChecksBySubscriptions(List.of(netflix))).willReturn(List.of());
            given(notificationGetService.findNotificationsBySubscriptions(List.of(netflix))).willReturn(List.of());

            // when
            SubscriptionDeletionResponse response = subscriptionUseCase.deleteSubscriptions(userId,
                request(netflix.getId(), netflix.getId()));

            // then
            assertThat(response.deletedCount()).isEqualTo(1);
            assertThat(netflix.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("없거나 다른 회원의 구독이 하나라도 있으면 SUBSCRIPTION_NOT_FOUND 예외를 던지고 아무것도 삭제하지 않는다")
        void throwsWhenAnySubscriptionNotFound() {
            // given — 요청 2건 중 본인 구독 1건만 조회됨 (다른 하나는 없거나 다른 회원 구독)
            Subscription netflix = subscription("넷플릭스");
            UUID othersSubscriptionId = UUID.randomUUID();
            givenUser();
            given(subscriptionGetService.findSubscriptionsByIds(user, Set.of(netflix.getId(), othersSubscriptionId)))
                .willReturn(List.of(netflix));

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.deleteSubscriptions(userId,
                request(netflix.getId(), othersSubscriptionId)))
                .isInstanceOf(SubscriptionNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
            assertThat(netflix.isDeleted()).isFalse();
            verifyNoInteractions(subscriptionCheckGetService, subscriptionCheckCancelReasonGetService,
                notificationGetService);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 아무것도 삭제하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.deleteSubscriptions(userId, request(UUID.randomUUID())))
                .isInstanceOf(UserNotFoundException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService, subscriptionCheckGetService,
                subscriptionCheckCancelReasonGetService, notificationGetService);
        }
    }

    @Nested
    @DisplayName("getCancelGuide")
    class GetCancelGuide {

        private static final String APP_STORE_URL = "https://apps.apple.com/account/subscriptions";
        private static final String GOOGLE_PLAY_URL = "https://play.google.com/store/account/subscriptions";
        private static final String WEB_CAUTION = "해지해도 남은 기간까지는 혜택을 쓸 수 있어요";

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");

        private ServiceCatalog catalog(String name, String cancelUrl, String objectParticle) {
            ServiceCatalog service = ServiceCatalog.create(name, null, null, Category.VIDEO_OTT,
                "https://logo.example.com/" + name + ".png", null, cancelUrl, 1);
            ReflectionTestUtils.setField(service, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(service, "objectParticle", objectParticle);
            return service;
        }

        private Subscription fromCatalog(ServiceCatalog service, PaymentMethod paymentMethod) {
            Subscription subscription = Subscription.createFromCatalog(user, service, service.getCategory(), 13500, 1,
                BillingCycleUnit.MONTH, LocalDate.now().plusDays(5), paymentMethod, RegistrationSource.MANUAL);
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        private Subscription custom(String name, PaymentMethod paymentMethod) {
            Subscription subscription = Subscription.createCustom(user, name, Category.ETC, 9900, 1,
                BillingCycleUnit.MONTH, LocalDate.now().plusDays(5), paymentMethod, RegistrationSource.MANUAL);
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        private CancelGuideResponse getGuideOf(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
            return subscriptionUseCase.getCancelGuide(userId, subscription.getId());
        }

        @Test
        @DisplayName("APP_STORE면 X-01 steps · caution과 App Store 구독 관리 링크를 반환한다")
        void returnsAppStoreGuide() {
            // given
            Subscription subscription = fromCatalog(catalog("티빙", "https://www.tving.com/cancel", null),
                PaymentMethod.APP_STORE);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.serviceName()).isEqualTo("티빙");
            assertThat(result.paymentMethod()).isEqualTo(PaymentMethod.APP_STORE);
            assertThat(result.steps()).containsExactly(
                "아래 버튼을 눌러 App Store 구독 관리 화면을 열어요",
                "목록에서 티빙을 선택해요",
                "'구독 취소'를 누르면 끝!");
            assertThat(result.cancelUrl()).isEqualTo(APP_STORE_URL);
            assertThat(result.caution()).isEqualTo("다른 Apple ID로 결제했거나 가족 공유 중인 구독은 목록에 보이지 않을 수 있어요");
        }

        @Test
        @DisplayName("GOOGLE_PLAY면 X-03 steps · caution과 Google Play 정기 결제 링크를 반환한다")
        void returnsGooglePlayGuide() {
            // given
            Subscription subscription = fromCatalog(catalog("티빙", "https://www.tving.com/cancel", null),
                PaymentMethod.GOOGLE_PLAY);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.paymentMethod()).isEqualTo(PaymentMethod.GOOGLE_PLAY);
            assertThat(result.steps()).containsExactly(
                "아래 버튼을 눌러 Google Play 정기 결제 화면을 열어요",
                "목록에서 티빙을 선택해요",
                "'정기 결제 취소'를 누르면 끝!");
            assertThat(result.cancelUrl()).isEqualTo(GOOGLE_PLAY_URL);
            assertThat(result.caution()).isEqualTo("다른 Google 계정으로 결제한 구독은 목록에 보이지 않을 수 있어요");
        }

        @Test
        @DisplayName("WEB_DIRECT이고 서비스 cancelUrl이 있으면 X-04와 그 cancelUrl을 반환한다")
        void returnsWebGuideWithServiceCancelUrl() {
            // given
            String cancelUrl = "https://www.netflix.com/cancelplan";
            Subscription subscription = fromCatalog(catalog("넷플릭스", cancelUrl, null), PaymentMethod.WEB_DIRECT);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.steps()).containsExactly(
                "아래 버튼을 눌러 해지 페이지로 이동해요",
                "해지를 완료해요",
                "돌아와서 '해지 완료'를 눌러요");
            assertThat(result.cancelUrl()).isEqualTo(cancelUrl);
            assertThat(result.caution()).isEqualTo(WEB_CAUTION);
        }

        @Test
        @DisplayName("WEB_DIRECT이고 cancelUrl이 없으면 X-05, cancelUrl = null, steps에 서비스명이 들어간다")
        void returnsWebGuideWithoutCancelUrl() {
            // given
            Subscription subscription = fromCatalog(catalog("넷플릭스", null, null), PaymentMethod.WEB_DIRECT);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.steps()).containsExactly(
                "넷플릭스 앱이나 웹에서 해지 메뉴로 이동해요",
                "해지를 완료해요",
                "돌아와서 '해지했어요'를 눌러요");
            assertThat(result.cancelUrl()).isNull();
            assertThat(result.caution()).isEqualTo(WEB_CAUTION);
        }

        @Test
        @DisplayName("WEB_DIRECT이고 cancelUrl이 공백뿐이면 X-05로 보고 cancelUrl = null을 반환한다")
        void treatsBlankCancelUrlAsMissing() {
            // given
            Subscription subscription = fromCatalog(catalog("넷플릭스", " ", null), PaymentMethod.WEB_DIRECT);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.cancelUrl()).isNull();
            assertThat(result.steps().get(0)).isEqualTo("넷플릭스 앱이나 웹에서 해지 메뉴로 이동해요");
        }

        @Test
        @DisplayName("직접 입력 구독(serviceCatalog = null) + WEB_DIRECT면 X-05를 반환한다")
        void returnsWebGuideWithoutCancelUrlForCustomSubscription() {
            // given
            Subscription subscription = custom("동네 헬스장", PaymentMethod.WEB_DIRECT);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.serviceName()).isEqualTo("동네 헬스장");
            assertThat(result.steps().get(0)).isEqualTo("동네 헬스장 앱이나 웹에서 해지 메뉴로 이동해요");
            assertThat(result.cancelUrl()).isNull();
        }

        @Test
        @DisplayName("직접 입력 구독도 APP_STORE면 서비스명과 조사가 들어간 X-01을 반환한다")
        void returnsAppStoreGuideForCustomSubscription() {
            // given
            Subscription subscription = custom("동네 헬스장", PaymentMethod.APP_STORE);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.steps().get(1)).isEqualTo("목록에서 동네 헬스장을 선택해요");
            assertThat(result.cancelUrl()).isEqualTo(APP_STORE_URL);
        }

        @Test
        @DisplayName("받침 있는 서비스명은 '을'(티빙을), 없는 서비스명은 '를'(넷플릭스를)을 쓴다")
        void choosesParticleByFinalConsonant() {
            // given
            Subscription withFinalConsonant = fromCatalog(catalog("티빙", null, null), PaymentMethod.APP_STORE);
            Subscription withoutFinalConsonant = fromCatalog(catalog("쿠팡플레이", null, null), PaymentMethod.APP_STORE);
            Subscription endingWithEu = fromCatalog(catalog("넷플릭스", null, null), PaymentMethod.APP_STORE);

            // when & then
            assertThat(getGuideOf(withFinalConsonant).steps().get(1)).isEqualTo("목록에서 티빙을 선택해요");
            assertThat(getGuideOf(withoutFinalConsonant).steps().get(1)).isEqualTo("목록에서 쿠팡플레이를 선택해요");
            assertThat(getGuideOf(endingWithEu).steps().get(1)).isEqualTo("목록에서 넷플릭스를 선택해요");
        }

        @Test
        @DisplayName("영문으로 끝나는 서비스명은 services.object_particle 값을 쓴다")
        void usesServiceObjectParticleForEnglishName() {
            // given
            Subscription subscription = fromCatalog(catalog("ChatGPT Plus", null, "을"), PaymentMethod.GOOGLE_PLAY);

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.steps().get(1)).isEqualTo("목록에서 ChatGPT Plus을 선택해요");
        }

        @Test
        @DisplayName("영문으로 끝나는 서비스명에 object_particle이 없으면 '를'을 쓴다")
        void defaultsToReulForEnglishNameWithoutObjectParticle() {
            // given
            Subscription catalogSubscription = fromCatalog(catalog("YouTube Premium", null, null),
                PaymentMethod.APP_STORE);
            Subscription customSubscription = custom("Notion", PaymentMethod.APP_STORE);

            // when & then
            assertThat(getGuideOf(catalogSubscription).steps().get(1)).isEqualTo("목록에서 YouTube Premium를 선택해요");
            assertThat(getGuideOf(customSubscription).steps().get(1)).isEqualTo("목록에서 Notion를 선택해요");
        }

        @Test
        @DisplayName("구독 종료(ENDED) 구독이어도 해지 안내를 반환한다")
        void returnsGuideForEndedSubscription() {
            // given
            Subscription subscription = fromCatalog(catalog("티빙", null, null), PaymentMethod.APP_STORE);
            subscription.cancel(LocalDate.now());

            // when
            CancelGuideResponse result = getGuideOf(subscription);

            // then
            assertThat(result.cancelUrl()).isEqualTo(APP_STORE_URL);
        }

        @Test
        @DisplayName("구독이 없거나 다른 회원 것이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getCancelGuide(userId, subscriptionId))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 구독을 조회하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.getCancelGuide(userId, UUID.randomUUID()))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }
    }

    @Nested
    @DisplayName("cancelSubscription")
    class CancelSubscription {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");

        private Subscription active() {
            Subscription subscription = Subscription.createCustom(user, "왓챠", Category.VIDEO_OTT, 7900, 1,
                BillingCycleUnit.MONTH, LocalDate.now().plusDays(5), PaymentMethod.WEB_DIRECT,
                RegistrationSource.MANUAL);
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        private void givenSubscription(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
        }

        @Test
        @DisplayName("구독 중인 구독을 구독 종료로 바꾸고 해지일을 오늘로 저장한다")
        void cancelsActiveSubscription() {
            // given
            Subscription subscription = active();
            givenSubscription(subscription);

            // when
            subscriptionUseCase.cancelSubscription(userId, subscription.getId());

            // then
            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ENDED);
            assertThat(subscription.getCanceledOn()).isEqualTo(LocalDate.now());
        }

        @Test
        @DisplayName("응답에 구독 ID · 상태(ENDED) · 해지일(오늘)을 담는다")
        void returnsCanceledSubscription() {
            // given
            Subscription subscription = active();
            givenSubscription(subscription);

            // when
            SubscriptionCancelResponse result = subscriptionUseCase.cancelSubscription(userId, subscription.getId());

            // then
            assertThat(result.subscriptionId()).isEqualTo(subscription.getId());
            assertThat(result.status()).isEqualTo(SubscriptionStatus.ENDED);
            assertThat(result.canceledAt()).isEqualTo(LocalDate.now());
        }

        @Test
        @DisplayName("이미 구독 종료된 구독이면 SUBSCRIPTION_ALREADY_ENDED 예외를 던지고 해지일을 바꾸지 않는다")
        void throwsWhenAlreadyEnded() {
            // given
            Subscription subscription = active();
            LocalDate canceledOn = LocalDate.now().minusDays(10);
            subscription.cancel(canceledOn);
            givenSubscription(subscription);

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.cancelSubscription(userId, subscription.getId()))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_ALREADY_ENDED);
            assertThat(subscription.getCanceledOn()).isEqualTo(canceledOn);
        }

        @Test
        @DisplayName("구독이 없거나 다른 회원 것이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.cancelSubscription(userId, subscriptionId))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 구독을 조회하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.cancelSubscription(userId, UUID.randomUUID()))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }
    }

    @Nested
    @DisplayName("reactivateSubscription")
    class ReactivateSubscription {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate today = LocalDate.now();
        private final LocalDate oldAnchor = today.minusMonths(10);
        private final LocalDate oldStartedOn = today.minusMonths(10);
        private final LocalDate oldCanceledOn = today.minusMonths(6);
        private final LocalDate nextBillingDate = today.plusDays(20);
        private final ServiceCatalog netflix = service("넷플릭스", Category.VIDEO_OTT,
            "https://logo.example.com/netflix.png");

        private Subscription persisted(Subscription subscription) {
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(subscription, "createdAt", oldStartedOn.atStartOfDay());
            ReflectionTestUtils.setField(subscription, "startedOn", oldStartedOn);
            return subscription;
        }

        private Subscription endedFromCatalog() {
            Subscription subscription = Subscription.createFromCatalog(user, netflix, Category.VIDEO_OTT, 17000, 1,
                BillingCycleUnit.MONTH, oldAnchor, PaymentMethod.APP_STORE, RegistrationSource.MANUAL);
            subscription.changeSteadyUse(true);
            subscription.cancel(oldCanceledOn);
            return persisted(subscription);
        }

        private Subscription endedCustom() {
            Subscription subscription = Subscription.createCustom(user, "동네 헬스장", Category.ETC, 50000, 1,
                BillingCycleUnit.MONTH, oldAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL);
            subscription.cancel(oldCanceledOn);
            return persisted(subscription);
        }

        private void givenSubscription(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
        }

        private ReactivateSubscriptionRequest request(String serviceName) {
            return new ReactivateSubscriptionRequest(serviceName, Category.ENTERTAINMENT, 19000, 3,
                BillingCycleUnit.MONTH, nextBillingDate, PaymentMethod.GOOGLE_PLAY);
        }

        private SubscriptionReactivationResponse reactivate(Subscription subscription) {
            return reactivate(subscription, null);
        }

        private SubscriptionReactivationResponse reactivate(Subscription subscription, String serviceName) {
            return subscriptionUseCase.reactivateSubscription(userId, subscription.getId(), request(serviceName));
        }

        @Test
        @DisplayName("구독 종료 구독을 구독 중으로 바꾸고 해지일을 지우며 결제 기준일 · 시작일을 새로 저장한다")
        void reactivatesEndedSubscription() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            reactivate(subscription);

            // then
            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(subscription.getCanceledOn()).isNull();
            assertThat(subscription.getBillingAnchorOn()).isEqualTo(nextBillingDate);
            assertThat(subscription.startedOn()).isEqualTo(today);
        }

        @Test
        @DisplayName("응답에 같은 구독 ID와 상태(ACTIVE)를 담는다")
        void returnsSameSubscriptionId() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            SubscriptionReactivationResponse result = reactivate(subscription);

            // then
            assertThat(result.subscriptionId()).isEqualTo(subscription.getId());
            assertThat(result.status()).isEqualTo(SubscriptionStatus.ACTIVE);
        }

        @Test
        @DisplayName("카테고리 · 금액 · 결제 주기 · 결제 경로를 요청한 값으로 덮어쓰고, 꾸준히 쓰는 구독 여부는 유지한다")
        void overwritesPaymentInfo() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            reactivate(subscription);

            // then
            assertThat(subscription.getCategory()).isEqualTo(Category.ENTERTAINMENT);
            assertThat(subscription.getAmount()).isEqualTo(19000);
            assertThat(subscription.getBillingCycleValue()).isEqualTo(3);
            assertThat(subscription.getBillingCycleUnit()).isEqualTo(BillingCycleUnit.MONTH);
            assertThat(subscription.getPaymentMethod()).isEqualTo(PaymentMethod.GOOGLE_PLAY);
            assertThat(subscription.isSteadyUse()).isTrue();
        }

        @Test
        @DisplayName("직접 입력 구독은 요청한 서비스명을 앞뒤 공백을 제거해 저장하고, null이면 기존 이름을 유지한다")
        void updatesCustomName() {
            // given
            Subscription renamed = endedCustom();
            Subscription kept = endedCustom();
            givenSubscription(renamed);
            given(subscriptionGetService.findSubscription(user, kept.getId())).willReturn(Optional.of(kept));

            // when
            reactivate(renamed, "  동네 필라테스  ");
            reactivate(kept, null);

            // then
            assertThat(renamed.getName()).isEqualTo("동네 필라테스");
            assertThat(kept.getName()).isEqualTo("동네 헬스장");
        }

        @Test
        @DisplayName("사전 등록 서비스는 요청한 서비스명을 무시하고 서비스명 스냅샷을 유지한다")
        void ignoresServiceNameForCatalogService() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            reactivate(subscription, "다른 이름");

            // then
            assertThat(subscription.getName()).isEqualTo("넷플릭스");
        }

        @Test
        @DisplayName("재등록 후 지금까지 결제 횟수는 재등록일부터 센다 (쉬었던 기간의 결제일을 세지 않음)")
        void countsPaymentsFromReactivation() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            reactivate(subscription);
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId, subscription.getId(), null);

            // then
            assertThat(detail.startedAt()).isEqualTo(today);
            assertThat(detail.paidCount()).isZero();
            assertThat(detail.totalPaidAmount()).isZero();
        }

        @Test
        @DisplayName("재등록 후 재등록일 전 날짜로 상세를 조회하면 구독 종료 상태이고 다음 결제일 · D-n을 반환하지 않는다")
        void hidesNextBillingDateBeforeReactivation() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());
            reactivate(subscription);

            // when
            SubscriptionDetailResponse detail = subscriptionUseCase.getSubscription(userId, subscription.getId(),
                today.minusMonths(3));

            // then
            assertThat(detail.status()).isEqualTo(SubscriptionStatus.ENDED);
            assertThat(detail.nextBillingDate()).isNull();
            assertThat(detail.dDay()).isNull();
        }

        @Test
        @DisplayName("직접 입력 구독은 중복 검사 없이 재등록한다")
        void reactivatesCustomWithoutDuplicateCheck() {
            // given
            Subscription subscription = endedCustom();
            givenSubscription(subscription);

            // when
            reactivate(subscription);

            // then
            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            verify(subscriptionGetService, never()).findActiveServiceIds(any());
        }

        @Test
        @DisplayName("같은 서비스를 이미 구독 중이면 DUPLICATE_SUBSCRIPTION 예외를 던지고 상태를 바꾸지 않는다")
        void throwsWhenSameServiceActive() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of(netflix.getId()));

            // when & then
            assertThatThrownBy(() -> reactivate(subscription))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.DUPLICATE_SUBSCRIPTION);
            assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ENDED);
            assertThat(subscription.getCanceledOn()).isEqualTo(oldCanceledOn);
        }

        @Test
        @DisplayName("이미 구독 중인 구독이면 SUBSCRIPTION_NOT_ENDED 예외를 던진다")
        void throwsWhenNotEnded() {
            // given
            Subscription subscription = persisted(Subscription.createCustom(user, "왓챠", Category.VIDEO_OTT, 7900, 1,
                BillingCycleUnit.MONTH, oldAnchor, PaymentMethod.WEB_DIRECT, RegistrationSource.MANUAL));
            givenSubscription(subscription);

            // when & then
            assertThatThrownBy(() -> reactivate(subscription))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_ENDED);
            assertThat(subscription.getBillingAnchorOn()).isEqualTo(oldAnchor);
        }

        @Test
        @DisplayName("구독이 없거나 다른 회원 것이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.reactivateSubscription(userId, subscriptionId,
                request(null)))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 구독을 조회하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.reactivateSubscription(userId, UUID.randomUUID(),
                request(null)))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }

        @Test
        @DisplayName("재등록하면 회원 ID와 구독 ID로 결제일 변경 이벤트를 발행한다 (알림 즉시 발송)")
        void publishesBillingChangedEvent() {
            // given
            Subscription subscription = endedFromCatalog();
            givenSubscription(subscription);
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of());

            // when
            reactivate(subscription);

            // then
            verify(eventPublisher).publishEvent(
                new SubscriptionBillingChangedEvent(userId, List.of(subscription.getId())));
        }
    }

    @Nested
    @DisplayName("changeSubscriptionSteady")
    class ChangeSubscriptionSteady {

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");

        private Subscription active() {
            Subscription subscription = Subscription.createCustom(user, "왓챠", Category.VIDEO_OTT, 7900, 1,
                BillingCycleUnit.MONTH, LocalDate.now().plusDays(5), PaymentMethod.WEB_DIRECT,
                RegistrationSource.MANUAL);
            ReflectionTestUtils.setField(subscription, "id", UUID.randomUUID());
            return subscription;
        }

        private void givenSubscription(Subscription subscription) {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscription.getId()))
                .willReturn(Optional.of(subscription));
        }

        @Test
        @DisplayName("구독 중인 구독을 꾸준히 쓰는 구독으로 켜고, 응답에 구독 ID · 변경된 값(true)을 담는다")
        void turnsOnSteadyUse() {
            // given
            Subscription subscription = active();
            givenSubscription(subscription);

            // when
            SubscriptionSteadyResponse result = subscriptionUseCase.changeSubscriptionSteady(userId,
                subscription.getId(), new ChangeSubscriptionSteadyRequest(true));

            // then
            assertThat(subscription.isSteadyUse()).isTrue();
            assertThat(result.subscriptionId()).isEqualTo(subscription.getId());
            assertThat(result.isSteady()).isTrue();
        }

        @Test
        @DisplayName("꾸준히 쓰는 구독을 끄면 false로 바꾼다")
        void turnsOffSteadyUse() {
            // given
            Subscription subscription = active();
            subscription.changeSteadyUse(true);
            givenSubscription(subscription);

            // when
            SubscriptionSteadyResponse result = subscriptionUseCase.changeSubscriptionSteady(userId,
                subscription.getId(), new ChangeSubscriptionSteadyRequest(false));

            // then
            assertThat(subscription.isSteadyUse()).isFalse();
            assertThat(result.isSteady()).isFalse();
        }

        @Test
        @DisplayName("현재 값과 같은 값으로 요청해도 예외 없이 같은 값을 반환한다")
        void keepsSameValue() {
            // given
            Subscription subscription = active();
            subscription.changeSteadyUse(true);
            givenSubscription(subscription);

            // when
            SubscriptionSteadyResponse result = subscriptionUseCase.changeSubscriptionSteady(userId,
                subscription.getId(), new ChangeSubscriptionSteadyRequest(true));

            // then
            assertThat(subscription.isSteadyUse()).isTrue();
            assertThat(result.isSteady()).isTrue();
        }

        @Test
        @DisplayName("구독 종료된 구독이면 SUBSCRIPTION_NOT_ACTIVE 예외를 던지고 값을 바꾸지 않는다")
        void throwsWhenEnded() {
            // given
            Subscription subscription = active();
            subscription.cancel(LocalDate.now().minusDays(10));
            givenSubscription(subscription);

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.changeSubscriptionSteady(userId, subscription.getId(),
                new ChangeSubscriptionSteadyRequest(true)))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_ACTIVE);
            assertThat(subscription.isSteadyUse()).isFalse();
        }

        @Test
        @DisplayName("구독이 없거나 삭제됐거나 다른 회원 것이면 SUBSCRIPTION_NOT_FOUND 예외를 던진다")
        void throwsWhenSubscriptionNotFound() {
            // given
            UUID subscriptionId = UUID.randomUUID();
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
            given(subscriptionGetService.findSubscription(user, subscriptionId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.changeSubscriptionSteady(userId, subscriptionId,
                new ChangeSubscriptionSteadyRequest(true)))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 구독을 조회하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> subscriptionUseCase.changeSubscriptionSteady(userId, UUID.randomUUID(),
                new ChangeSubscriptionSteadyRequest(true)))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionGetService);
        }
    }

    @Nested
    @DisplayName("analyzeScreenshots")
    class AnalyzeScreenshots {

        private static final byte[] PNG_HEADER = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        private static final byte[] JPEG_HEADER = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        private static final byte[] GIF_HEADER = {0x47, 0x49, 0x46, 0x38, 0x39, 0x61};

        private final UUID userId = UUID.randomUUID();
        private final User user = User.create(SocialProvider.GOOGLE, "social-sub-123", "user@example.com", "홍길동");
        private final LocalDate today = LocalDate.now();
        private final LocalDate nextBillingDate = today.plusDays(10);

        private final ServiceCatalog claudePro = service("Claude Pro", Category.PRODUCTIVITY_AI,
            "https://logo.example.com/claude.png");
        private final ServiceCatalog spotify = service("Spotify Individual", Category.MUSIC, null);

        @Captor
        private ArgumentCaptor<List<ScreenshotImage>> imagesCaptor;

        private MultipartFile png(String filename) {
            return new MockMultipartFile("images", filename, "image/png", PNG_HEADER);
        }

        private MultipartFile jpeg(String filename) {
            return new MockMultipartFile("images", filename, "image/jpeg", JPEG_HEADER);
        }

        private ScreenshotCandidate candidate(ServiceCatalog service, Integer amount, LocalDate date,
                                              ScreenshotReviewField... reviewFields) {
            return ScreenshotCandidate.of(service.getId(), amount, 1, BillingCycleUnit.MONTH, date,
                PaymentMethod.APP_STORE, reviewFields.length > 0, List.of(reviewFields));
        }

        private void givenUser() {
            given(userGetService.findUserById(userId)).willReturn(Optional.of(user));
        }

        private void givenCandidates(ScreenshotCandidate... candidates) {
            given(subscriptionScreenshotAnalyzer.analyzeScreenshots(any(), any())).willReturn(List.of(candidates));
        }

        private void givenServices(ServiceCatalog... services) {
            given(serviceCatalogGetService.findActiveServicesByIds(any())).willReturn(List.of(services));
        }

        private void givenActiveServiceIds(UUID... serviceIds) {
            given(subscriptionGetService.findActiveServiceIds(user)).willReturn(Set.of(serviceIds));
        }

        private ScreenshotAnalysisResponse analyze(MultipartFile... images) {
            return subscriptionUseCase.analyzeScreenshots(userId, List.of(images));
        }

        private void assertErrorCode(Runnable call, SubscriptionErrorCode errorCode) {
            assertThatThrownBy(call::run)
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(errorCode);
        }

        @Test
        @DisplayName("OCR 후보를 응답 순서대로 반환하고 serviceName·category·logoUrl은 DB 서비스 값으로 채운다")
        void returnsCandidatesInOcrOrderWithCatalogValues() {
            // given
            givenUser();
            givenCandidates(candidate(spotify, 10900, nextBillingDate), candidate(claudePro, 33000, nextBillingDate));
            givenServices(claudePro, spotify);
            givenActiveServiceIds();

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates())
                .extracting(ScreenshotCandidateResponse::serviceId, ScreenshotCandidateResponse::serviceName,
                    ScreenshotCandidateResponse::category, ScreenshotCandidateResponse::logoUrl)
                .containsExactly(
                    tuple(spotify.getId(), "Spotify Individual", Category.MUSIC, null),
                    tuple(claudePro.getId(), "Claude Pro", Category.PRODUCTIVITY_AI,
                        "https://logo.example.com/claude.png"));
        }

        @Test
        @DisplayName("업로드 순서 그대로 analyzer에 전달하고 referenceDate는 오늘이다")
        void passesImagesInUploadOrderWithToday() {
            // given
            givenUser();
            givenCandidates();

            // when
            analyze(png("first.png"), jpeg("second.jpg"), png("third.png"));

            // then
            verify(subscriptionScreenshotAnalyzer).analyzeScreenshots(imagesCaptor.capture(), eq(today));
            assertThat(imagesCaptor.getValue())
                .extracting(ScreenshotImage::filename, ScreenshotImage::contentType)
                .containsExactly(
                    tuple("first.png", "image/png"),
                    tuple("second.jpg", "image/jpeg"),
                    tuple("third.png", "image/png"));
        }

        @Test
        @DisplayName("needsReview·reviewFields·amount·결제 주기·다음 결제일·paymentMethod는 OCR 값을 그대로 응답한다")
        void returnsOcrPaymentValues() {
            // given
            givenUser();
            ScreenshotCandidate yearly = ScreenshotCandidate.of(claudePro.getId(), 330000, 1, BillingCycleUnit.YEAR,
                nextBillingDate, PaymentMethod.APP_STORE, true, List.of(ScreenshotReviewField.SERVICE));
            givenCandidates(yearly);
            givenServices(claudePro);
            givenActiveServiceIds();

            // when
            ScreenshotCandidateResponse candidate = analyze(png("1.png")).candidates().getFirst();

            // then
            assertThat(candidate.amount()).isEqualTo(330000);
            assertThat(candidate.billingCycleValue()).isEqualTo(1);
            assertThat(candidate.billingCycleUnit()).isEqualTo(BillingCycleUnit.YEAR);
            assertThat(candidate.nextBillingDate()).isEqualTo(nextBillingDate);
            assertThat(candidate.paymentMethod()).isEqualTo(PaymentMethod.APP_STORE);
            assertThat(candidate.needsReview()).isTrue();
            assertThat(candidate.reviewFields()).containsExactly(ScreenshotReviewField.SERVICE);
        }

        @Test
        @DisplayName("확인할 필드가 없으면 needsReview = false, reviewFields는 빈 배열로 응답한다")
        void returnsRegistrableCandidate() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 33000, nextBillingDate));
            givenServices(claudePro);
            givenActiveServiceIds();

            // when
            ScreenshotCandidateResponse candidate = analyze(png("1.png")).candidates().getFirst();

            // then
            assertThat(candidate.needsReview()).isFalse();
            assertThat(candidate.reviewFields()).isEmpty();
        }

        @Test
        @DisplayName("OCR 후보가 없으면 서비스를 조회하지 않고 빈 candidates를 반환한다")
        void returnsEmptyWhenOcrFindsNothing() {
            // given
            givenUser();
            givenCandidates();

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates()).isEmpty();
            verifyNoInteractions(serviceCatalogGetService, subscriptionGetService);
        }

        @Test
        @DisplayName("회원이 ACTIVE로 구독 중인 서비스 후보는 제외한다")
        void excludesAlreadySubscribedServices() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 33000, nextBillingDate), candidate(spotify, 10900, nextBillingDate));
            givenServices(claudePro, spotify);
            givenActiveServiceIds(claudePro.getId());

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates()).extracting(ScreenshotCandidateResponse::serviceId)
                .containsExactly(spotify.getId());
        }

        @Test
        @DisplayName("DB에 없거나 비활성인 serviceId 후보는 예외 없이 제외한다")
        void excludesUnknownServices() {
            // given
            givenUser();
            ServiceCatalog removed = service("삭제된 서비스", Category.ETC, null);
            givenCandidates(candidate(removed, 5000, nextBillingDate), candidate(claudePro, 33000, nextBillingDate));
            givenServices(claudePro);
            givenActiveServiceIds();

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates()).extracting(ScreenshotCandidateResponse::serviceId)
                .containsExactly(claudePro.getId());
        }

        @Test
        @DisplayName("모든 후보가 제외되면 빈 candidates를 반환한다")
        void returnsEmptyWhenAllExcluded() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 33000, nextBillingDate));
            givenServices(claudePro);
            givenActiveServiceIds(claudePro.getId());

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates()).isEmpty();
        }

        @Test
        @DisplayName("같은 serviceId 후보가 둘이면 둘 다 반환한다")
        void keepsDuplicateServiceCandidates() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 33000, nextBillingDate, ScreenshotReviewField.SERVICE),
                candidate(claudePro, 33000, nextBillingDate.plusDays(3), ScreenshotReviewField.SERVICE));
            givenServices(claudePro);
            givenActiveServiceIds();

            // when
            ScreenshotAnalysisResponse response = analyze(png("1.png"));

            // then
            assertThat(response.candidates()).hasSize(2)
                .allSatisfy(candidate -> assertThat(candidate.reviewFields())
                    .containsExactly(ScreenshotReviewField.SERVICE));
        }

        @Test
        @DisplayName("amount가 0 이하면 null로 바꾸고 AMOUNT를 넣어 needsReview = true로 반환한다")
        void correctsNonPositiveAmount() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 0, nextBillingDate));
            givenServices(claudePro);
            givenActiveServiceIds();

            // when
            ScreenshotCandidateResponse candidate = analyze(png("1.png")).candidates().getFirst();

            // then
            assertThat(candidate.amount()).isNull();
            assertThat(candidate.reviewFields()).containsExactly(ScreenshotReviewField.AMOUNT);
            assertThat(candidate.needsReview()).isTrue();
        }

        @Test
        @DisplayName("nextBillingDate가 오늘 이전이면 NEXT_BILLING_DATE를 넣어 needsReview = true로 반환한다")
        void flagsPastNextBillingDate() {
            // given
            givenUser();
            givenCandidates(candidate(claudePro, 33000, today.minusDays(1)), candidate(spotify, 10900, today));
            givenServices(claudePro, spotify);
            givenActiveServiceIds();

            // when
            List<ScreenshotCandidateResponse> candidates = analyze(png("1.png")).candidates();

            // then
            assertThat(candidates.get(0).reviewFields()).containsExactly(ScreenshotReviewField.NEXT_BILLING_DATE);
            assertThat(candidates.get(0).needsReview()).isTrue();
            assertThat(candidates.get(1).reviewFields()).isEmpty();
            assertThat(candidates.get(1).needsReview()).isFalse();
        }

        @Test
        @DisplayName("images 파트가 없으면 INVALID_SCREENSHOT_COUNT 예외를 던지고 OCR을 호출하지 않는다")
        void rejectsMissingImages() {
            // given
            givenUser();

            // when & then
            assertErrorCode(() -> subscriptionUseCase.analyzeScreenshots(userId, null),
                SubscriptionErrorCode.INVALID_SCREENSHOT_COUNT);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }

        @Test
        @DisplayName("이미지가 0장이면 INVALID_SCREENSHOT_COUNT 예외를 던지고 OCR을 호출하지 않는다")
        void rejectsEmptyImages() {
            // given
            givenUser();

            // when & then
            assertErrorCode(() -> subscriptionUseCase.analyzeScreenshots(userId, List.of()),
                SubscriptionErrorCode.INVALID_SCREENSHOT_COUNT);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }

        @Test
        @DisplayName("이미지가 6장이면 INVALID_SCREENSHOT_COUNT 예외를 던지고 OCR을 호출하지 않는다")
        void rejectsSixImages() {
            // given
            givenUser();

            // when & then
            assertErrorCode(() -> analyze(png("1.png"), png("2.png"), png("3.png"), png("4.png"), png("5.png"),
                png("6.png")), SubscriptionErrorCode.INVALID_SCREENSHOT_COUNT);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }

        @Test
        @DisplayName("10MB를 넘는 이미지가 있으면 SCREENSHOT_TOO_LARGE 예외를 던지고 OCR을 호출하지 않는다")
        void rejectsTooLargeImage() {
            // given
            givenUser();
            byte[] large = new byte[(int) ScreenshotImage.MAX_SIZE_BYTES + 1];
            System.arraycopy(PNG_HEADER, 0, large, 0, PNG_HEADER.length);
            MultipartFile largePng = new MockMultipartFile("images", "large.png", "image/png", large);

            // when & then
            assertErrorCode(() -> analyze(png("1.png"), largePng), SubscriptionErrorCode.SCREENSHOT_TOO_LARGE);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }

        @Test
        @DisplayName("PNG·JPEG가 아닌 이미지(GIF 시그니처)가 있으면 UNSUPPORTED_SCREENSHOT_FORMAT 예외를 던지고 OCR을 호출하지 않는다")
        void rejectsUnsupportedFormat() {
            // given
            givenUser();
            MultipartFile gifNamedPng = new MockMultipartFile("images", "fake.png", "image/png", GIF_HEADER);

            // when & then
            assertErrorCode(() -> analyze(png("1.png"), gifNamedPng),
                SubscriptionErrorCode.UNSUPPORTED_SCREENSHOT_FORMAT);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }

        @Test
        @DisplayName("analyzer가 ScreenshotAnalysisFailedException을 던지면 그대로 전파한다")
        void propagatesAnalysisFailure() {
            // given
            givenUser();
            given(subscriptionScreenshotAnalyzer.analyzeScreenshots(any(), any()))
                .willThrow(new ScreenshotAnalysisFailedException());

            // when & then
            assertErrorCode(() -> analyze(png("1.png")), SubscriptionErrorCode.SCREENSHOT_ANALYSIS_FAILED);
            verifyNoInteractions(serviceCatalogGetService, subscriptionGetService);
        }

        @Test
        @DisplayName("회원이 없거나 탈퇴했으면 USER_NOT_FOUND 예외를 던지고 OCR을 호출하지 않는다")
        void throwsWhenUserNotFound() {
            // given
            given(userGetService.findUserById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> analyze(png("1.png")))
                .isInstanceOf(ApplicationException.class)
                .extracting(e -> ((ApplicationException) e).getErrorCode())
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(subscriptionScreenshotAnalyzer);
        }
    }
}
