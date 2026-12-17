package com.tripready.domain.notice.dto;

import com.tripready.domain.notice.entity.Notice;
import com.tripready.domain.notice.entity.NoticeCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 관리자 공지 작성·수정 폼 */
@Getter
@Setter
@NoArgsConstructor
public class NoticeForm {

    @NotNull(message = "분류를 선택해 주세요.")
    private NoticeCategory category = NoticeCategory.NOTICE;

    @NotBlank(message = "제목을 입력해 주세요.")
    @Size(max = 100, message = "제목은 100자 이하로 입력해 주세요.")
    private String title;

    @NotBlank(message = "내용을 입력해 주세요.")
    @Size(max = 5000, message = "내용은 5000자 이하로 입력해 주세요.")
    private String content;

    private boolean pinned;

    public static NoticeForm from(Notice notice) {
        NoticeForm form = new NoticeForm();
        form.category = notice.getCategory();
        form.title = notice.getTitle();
        form.content = notice.getContent();
        form.pinned = notice.isPinned();
        return form;
    }
}
