package com.smhrd.board.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 아래 3개는 DTO에 항상 추가하기
@Data
@NoArgsConstructor
@AllArgsConstructor

public class Board {
    private int uid;
    private String b_title;
    private String b_writer;
    private String b_content;
    private String b_img;
    private String b_created_at;
}
