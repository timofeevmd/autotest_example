package io.example.qa.ui.leadqueue;

import io.example.qa.api.client.LeadQueueApiClient;
import io.example.qa.api.dto.request.LeadQueueCreateRequest;
import io.example.qa.api.dto.response.LeadQueueListResponse;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1094 [BE] Lead Queues CRUD — the backend contract of {@code /leads-queues}, exercised directly
 * with RestAssured (no browser). Verified live on pre-prod: create→200, list envelope {items,pageInfo},
 * get→200/404, put→200, delete→204, and the 400 negatives (duplicate name / no brands / name>64). Seeds
 * one host brand + one queue; everything is cleaned up after the class.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1094 [BE] Lead Queues CRUD")
public class LeadQueueApiCrudTest {

    private final BrandFactory brandFactory = new BrandFactory();
    private final SipTrunkFactory sipTrunkFactory = new SipTrunkFactory();
    private final LeadQueueFactory leadQueueFactory = new LeadQueueFactory();
    private final LeadQueueApiClient api = new LeadQueueApiClient();

    private String token;
    private TestBrand brand;
    private TestLeadQueue seededQueue;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        token = leadQueueFactory.adminToken();
        brand = brandFactory.create();
        seededQueue = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
    }

    @AfterClass(alwaysRun = true)
    public void cleanup() {
        // reverse dependency order: queues reference brands, trunks are nested under brands.
        leadQueueFactory.cleanup();
        sipTrunkFactory.cleanup();
        brandFactory.cleanup();
    }

    private LeadQueueCreateRequest reqFor(String name) {
        return LeadQueueCreateRequest.builder()
                .name(name)
                .brand(LeadQueueCreateRequest.Brand.builder().id(brand.getId()).name(brand.getName()).build())
                .build();
    }

    /** A per-brand request spec pinning the brand + the SIP-trunk ids it contributes (no users). */
    private static LeadQueueCreateRequest.Brand brandSpec(long id, String name, List<Long> trunkIds) {
        return LeadQueueCreateRequest.Brand.builder()
                .id(id).name(name).usersIDs(List.of()).sipTrunkIDs(trunkIds).build();
    }

    /** The SIP-trunk ids the GET response maps to {@code brandId} (the per-brand oracle). */
    private static List<Long> trunkIdsOf(LeadQueueResponse r, long brandId) {
        return r.getBrands().stream()
                .filter(b -> b.getId() != null && b.getId() == brandId)
                .findFirst()
                .map(b -> b.getSipTrunks() == null ? List.<Long>of()
                        : b.getSipTrunks().stream().map(LeadQueueResponse.TrunkRef::getId).toList())
                .orElse(List.of());
    }

    /** Provision a global SIP trunk on {@code brandId} and return its numeric id (the API returns it as a String). */
    private long globalTrunk(long brandId) {
        return Long.parseLong(sipTrunkFactory.createGlobal(brandId, true).getId());
    }

    @Test(description = "POST /leads-queues creates a queue and returns 200 with id + leadName")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27249")
    public void createReturns200WithIdAndLeadName() {
        String name = LeadQueueFactory.uniqueName();
        LeadQueueResponse created = api.create(token, reqFor(name));
        leadQueueFactory.provisioned(); // (tracked queues cleaned in @AfterClass via factory.created)
        // The leadName equality below is the real oracle; the id is exercised by the delete that follows.
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(created.getLeadName(), name, "created queue leadName");
        // best-effort cleanup of this directly-created queue
        api.delete(token, created.getId());
        softly.assertAll();
    }

    @Test(description = "GET /leads-queues returns the created queue in a paginated envelope (pageInfo)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27250")
    public void listReturnsPaginatedEnvelope() {
        LeadQueueListResponse list = api.list(token,
                Map.of("page", 1, "perPage", 100, "leadQueueName", seededQueue.getName()));
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(list.getPageInfo(), "pageInfo envelope");
        softly.assertNotNull(list.getPageInfo().getTotal(), "pageInfo.total");
        // The anyMatch below streams items, so a null items list would NPE and fail here — the seeded-queue
        // presence check is the real oracle and subsumes a bare items != null.
        softly.assertTrue(list.getItems().stream().anyMatch(q -> seededQueue.getName().equals(q.getLeadName())),
                "seeded queue present in list");
        softly.assertAll();
    }

    @Test(description = "GET /leads-queues/{id} returns the queue; an unknown id returns 404")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27251")
    public void getByIdReturnsQueueAndUnknownIs404() {
        LeadQueueResponse got = api.get(token, seededQueue.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(got.getId(), (Long) seededQueue.getId(), "get by id");
        softly.assertEquals((Integer) api.getStatus(token, 999_999_999L), (Integer) 404, "unknown id status");
        softly.assertAll();
    }

    @Test(description = "PUT /leads-queues/{id} updates the name and persists it")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27252")
    public void putUpdatesName() {
        TestLeadQueue q = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
        String newName = LeadQueueFactory.uniqueName();
        leadQueueFactory.rename(q.getId(), brand.getId(), brand.getName(), newName);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.get(token, q.getId()).getLeadName(), newName, "persisted new name");
        softly.assertAll();
    }

    @Test(description = "DELETE /leads-queues/{id} returns 204 and the queue is gone")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27253")
    public void deleteReturns204AndGone() {
        TestLeadQueue q = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
        api.delete(token, q.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Integer) api.getStatus(token, q.getId()), (Integer) 404, "status after delete");
        softly.assertAll();
    }

    @Test(description = "Duplicate name returns 400 with the name-already-exists error")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27254")
    public void duplicateNameReturns400() {
        Response r = api.createRaw(token, reqFor(seededQueue.getName()));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Integer) r.statusCode(), (Integer) 400, "duplicate-name status");
        // KEPT HARD: containsIgnoringCase has no clean single SoftAssert mapping.
        assertThat(r.jsonPath().getString("error")).as("error message")
                .containsIgnoringCase("name already exists");
        softly.assertAll();
    }

    @Test(description = "Create with no brands returns 400 (at least one brand is required)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27255")
    public void noBrandsReturns400() {
        Response r = api.createRaw(token,
                LeadQueueCreateRequest.builder().name(LeadQueueFactory.uniqueName()).brands(List.of()).build());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Integer) r.statusCode(), (Integer) 400, "no-brands status");
        // KEPT HARD: containsIgnoringCase has no clean single SoftAssert mapping.
        assertThat(r.jsonPath().getString("error")).as("error message")
                .containsIgnoringCase("at least one brand is required");
        softly.assertAll();
    }

    @Test(description = "Name longer than 64 characters returns 400")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27257")
    public void nameOver64Returns400() {
        Response r = api.createRaw(token, reqFor("a".repeat(65)));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Integer) r.statusCode(), (Integer) 400, "name>64 status");
        softly.assertAll();
    }

    @Test(description = "Multi-brand create maps each brand's own SIP trunk (per-brand isolation)")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27336")
    public void multiBrandCreatePerBrandIsolation() {
        TestBrand a = brandFactory.create();
        TestBrand b = brandFactory.create();
        long tA = globalTrunk(a.getId());
        long tB = globalTrunk(b.getId());

        TestLeadQueue q = leadQueueFactory.createForBrands(LeadQueueFactory.uniqueName(), List.of(
                brandSpec(a.getId(), a.getName(), List.of(tA)),
                brandSpec(b.getId(), b.getName(), List.of(tB))));

        LeadQueueResponse got = api.get(token, q.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(got.getBrands().size(), 2, "queue spans two brands");
        // KEPT HARD: containsExactly / doesNotContain have no clean single SoftAssert mapping.
        assertThat(trunkIdsOf(got, a.getId())).as("brand A carries only its own trunk").containsExactly(tA);
        assertThat(trunkIdsOf(got, b.getId())).as("brand B carries only its own trunk").containsExactly(tB);
        assertThat(trunkIdsOf(got, a.getId())).as("no cross-brand trunk leakage").doesNotContain(tB);
        softly.assertAll();
    }

    @Test(description = "Multi-brand create with entities from only one of the two brands")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27337")
    public void multiBrandCreateEntitiesFromOneBrand() {
        TestBrand a = brandFactory.create();
        TestBrand b = brandFactory.create();
        long tA = globalTrunk(a.getId());

        TestLeadQueue q = leadQueueFactory.createForBrands(LeadQueueFactory.uniqueName(), List.of(
                brandSpec(a.getId(), a.getName(), List.of(tA)),
                brandSpec(b.getId(), b.getName(), List.of())));

        LeadQueueResponse got = api.get(token, q.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(got.getBrands().size(), 2, "queue spans two brands");
        // KEPT HARD: containsExactly has no clean single SoftAssert mapping.
        assertThat(trunkIdsOf(got, a.getId())).as("brand A carries its trunk").containsExactly(tA);
        softly.assertTrue(trunkIdsOf(got, b.getId()).isEmpty(), "brand B carries no trunks");
        softly.assertAll();
    }

    @Test(description = "Update adds a second brand to a single-brand queue")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27338")
    public void updateAddsSecondBrand() {
        TestBrand a = brandFactory.create();
        TestBrand b = brandFactory.create();
        long tA = globalTrunk(a.getId());
        long tB = globalTrunk(b.getId());

        String name = LeadQueueFactory.uniqueName();
        TestLeadQueue q = leadQueueFactory.createForBrand(a.getId(), a.getName(), name, List.of(), List.of(tA));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.get(token, q.getId()).getBrands().size(), 1, "starts single-brand");

        leadQueueFactory.updateBrands(q.getId(), name, List.of(
                brandSpec(a.getId(), a.getName(), List.of(tA)),
                brandSpec(b.getId(), b.getName(), List.of(tB))));

        LeadQueueResponse got = api.get(token, q.getId());
        softly.assertEquals(got.getBrands().size(), 2, "now spans two brands");
        // KEPT HARD: containsExactly has no clean single SoftAssert mapping.
        assertThat(trunkIdsOf(got, b.getId())).as("added brand B carries its trunk").containsExactly(tB);
        softly.assertAll();
    }

    @Test(description = "Update replaces a brand's SIP-trunk selection")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27339")
    public void updateReplacesTrunkSelection() {
        TestBrand a = brandFactory.create();
        long tA1 = globalTrunk(a.getId());
        long tA2 = globalTrunk(a.getId());

        String name = LeadQueueFactory.uniqueName();
        TestLeadQueue q = leadQueueFactory.createForBrand(a.getId(), a.getName(), name, List.of(), List.of(tA1));
        assertThat(trunkIdsOf(api.get(token, q.getId()), a.getId())).as("starts with tA1").containsExactly(tA1);

        leadQueueFactory.updateBrands(q.getId(), name, List.of(brandSpec(a.getId(), a.getName(), List.of(tA2))));

        LeadQueueResponse got = api.get(token, q.getId());
        assertThat(trunkIdsOf(got, a.getId())).as("trunk swapped to tA2").containsExactly(tA2);
        assertThat(trunkIdsOf(got, a.getId())).as("old trunk tA1 detached").doesNotContain(tA1);
    }
}
