# Bài 3: Luồng CI tuần tự và Job Isolation (payment-service)

Repo: https://github.com/nvkhai238/DevOps_Rikkei_Session07_Ex03
Run thành công cuối cùng: https://github.com/nvkhai238/DevOps_Rikkei_Session07_Ex03/actions/runs/48428564066

## Cấu trúc

```
.github/workflows/ci.yml        # pipeline 2 job
ex03/payment-service/           # Spring Boot 4.2, Gradle, Java 21
  src/main/.../FeeCalculator.java      # tính phí giao dịch 1.5%, tối thiểu 1.000 VND
  src/test/.../FeeCalculatorTest.java  # 3 unit test
  src/main/resources/application.yml   # DB_URL fallback sang H2 in-memory
```

`application.yml` đọc `DB_URL`, `DB_USER`, `DB_PASSWORD`. Môi trường thật truyền vào thông tin PostgreSQL. Trên CI không có biến nào, nên ứng dụng tự dùng H2 in-memory (`MODE=PostgreSQL`). Vì vậy test `contextLoads` và bước build không cần dựng PostgreSQL.

## Pipeline

```mermaid
flowchart LR
    push[push lên main] --> test
    subgraph test[Job test - runner 1]
      t1[checkout] --> t2[setup-java 21] --> t3[gradlew test]
    end
    subgraph build[Job build - runner 2, needs: test]
      b1[checkout] --> b2[setup-java 21] --> b3[gradlew bootJar] --> b4[upload-artifact]
    end
    test -- thành công --> build
    classDef g fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef d fill:#e2e8f0,stroke:#475569,color:#0f172a
    class push,t1,t2,t3,b1,b2,b3,b4 g
    class test,build d
```

- `needs: test` biến hai job song song thành tuần tự. Nếu `test` thất bại, `build` bị bỏ qua (skipped).
- Job Isolation: mỗi job chạy trên một máy ảo mới, sạch. Job `build` không thừa hưởng source code, JDK hay thư mục `build/` của job `test`. Vì vậy job `build` phải tự `checkout` và `setup-java` lại. Nếu muốn chuyển file giữa các job, phải dùng artifact hoặc cache.
- `cache: 'gradle'` trong `setup-java` lưu `~/.gradle/caches` giữa các lần chạy (xem run #1).

## Các lần chạy và kết luận

| Run | Thay đổi | Kết quả | Kết luận |
|-----|----------|---------|----------|
| #1 | Pipeline ban đầu | `test` thành công, `build` thất bại: `Received status code 429 from server: Too Many Requests` | Maven Central chặn tần suất tải từ IP của runner. Đây không phải lỗi cấu hình. Tôi thêm `cache: 'gradle'` để giảm số lần tải. |
| #2 | Thêm cache Gradle | Cả 2 job thành công, có artifact | |
| #3 | Cố ý sửa 1 test cho sai (mong đợi 2000, thực tế 1500) | `test` thất bại (`1 failed`), `Build Jar` hiện biểu tượng skipped và chạy 0s | `needs` hoạt động đúng: không có jar nào được build khi test fail. |
| #4 | Khôi phục test, bỏ `checkout` và `setup-java` trong job `build` | `build` lỗi: `An error occurred trying to start process '/usr/bin/bash' with working directory '.../ex03/payment-service'` | Runner của job `build` trống trơn, đến thư mục project cũng không có. Đây là bằng chứng cho Job Isolation. |
| #5 | Khôi phục workflow đầy đủ | Cả 2 job thành công. Test in ra 4 dòng PASSED, artifact `payment-service-jar` có file `payment-service-0.0.1-SNAPSHOT.jar` | Kết quả cuối. |

Commit đầu tiên có message là tên repo. Các commit sau là từng bước thử nghiệm mà đề yêu cầu, mỗi commit một bước.

## Kiểm chứng trong lab Ubuntu 24.04

Tôi chạy `./gradlew test` trong lab bằng Gradle toolchain JDK 21: 3 test trong `FeeCalculatorTest` và 1 test `contextLoads` đều đạt, `failures="0"`.

## Bằng chứng

- `pipeline_success.png`: 2 job tuần tự đều xanh, có artifact.
- `test_failed_build_skipped.png`: test fail và Build Jar bị skip.
- `isolation_no_checkout.png`: job build thiếu checkout nên lỗi.
- `run_logs.png`: log của 3 run trên, lấy bằng `gh run view` vì xem log trên web cần đăng nhập.
- `lab_unit_test.png`: chạy test trong lab.
- `run-output.txt`: output dạng text.
