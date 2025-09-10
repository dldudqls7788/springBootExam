package com.smhrd.board.controller;

import com.smhrd.board.dto.Board;
import com.smhrd.board.service.BoardMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Controller
public class BoardController {

    @Autowired
    private BoardMapper mapper;
    
    @Value("${save.path}")
    private String savePath;
    
    // 생성자에서 이미지 저장 폴더가 없으면 생성
    public BoardController() {
        // 이 생성자는 Spring이 객체를 만들 때 자동으로 실행됩니다
    }
    
    // 이미지 저장 폴더 확인 및 생성 메서드
    private void createSaveDirectoryIfNotExists() {
        try {
            // 저장 경로를 Path 객체로 변환
            Path saveDirectory = Paths.get(savePath);
            
            // 폴더가 존재하지 않으면 생성
            if (!Files.exists(saveDirectory)) {
                Files.createDirectories(saveDirectory);
                System.out.println("이미지 저장 폴더가 생성되었습니다: " + savePath);
            } else {
                System.out.println("이미지 저장 폴더가 이미 존재합니다: " + savePath);
            }
        } catch (Exception e) {
            System.out.println("이미지 저장 폴더 생성 중 오류 발생:");
            e.printStackTrace();
        }
    }

    @GetMapping("/")
    public String mainPage(Model model){

        // 2.기능 수행 -> 모든 게시글을 조회하는 작업
        List<Board> list = mapper.list();

        model.addAttribute("list", list);
        return "boardMain"; // -> /WEB-INF/views/boardMain.jsp 이동
    } // mainPage End

    @GetMapping("/board/form")
    public String formPage(){

        return "boardWrite";
    } // formPage End

    @PostMapping("/board/write")
    public String write(Board board, MultipartFile file){

        // 1.사용자가 입력한 게시글 데이터 확인
        System.out.println("입력된 게시글 정보: " + board);

        // 2.이미지 저장 폴더 확인 및 생성
        createSaveDirectoryIfNotExists();
        
        // 3.이미지 파일 처리
        if(file.isEmpty()){
            // 파일이 선택되지 않았을 때
            System.out.println("이미지 파일이 선택되지 않았습니다");
            board.setB_img(null); // 이미지 없음으로 설정
        }else{
            // 파일이 선택되었을 때
            try {
                // 1.파일 이름이 중복되지 않도록 랜덤값 생성
                String uuid = UUID.randomUUID().toString();
                String originalFilename = file.getOriginalFilename();
                
                // 2.파일 확장자 추출
                String fileExtension = "";
                if(originalFilename != null && originalFilename.contains(".")){
                    fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                
                // 3.고유한 파일명 생성 (UUID + 확장자)
                String uniqueFilename = uuid + fileExtension;
                
                System.out.println("원본 파일명: " + originalFilename);
                System.out.println("저장될 파일명: " + uniqueFilename);
                
                // 4.폴더 경로와 파일 이름을 하나로 병합
                Path filePath = Paths.get(savePath + uniqueFilename);
                
                // 5.해당 경로에 파일 저장
                file.transferTo(filePath);
                
                // 6.Board객체에 이미지 파일명 저장
                // -> path로 저장하지 않는 이유는 외부에서 로컬PC의 C드라이브로 직접적인 접근 불가!
                // -> 요청이 들어왔을 때 ResourceConfig에서 실제 파일을 접근할 수 있도록 설정
                board.setB_img(uniqueFilename);
                
                System.out.println("이미지 파일이 성공적으로 저장되었습니다: " + uniqueFilename);

            }catch (Exception e){
                System.out.println("파일 저장 중 오류 발생:");
                e.printStackTrace();
            }
        }

        // 3.기능수행 --> 사용자가 입력한 게시글 내용(제목, 작성자, 내용, 이미지 등)을 데이터베이스에 적용
        mapper.write(board);

        return "redirect:/";
    } // write End
    // @PathVariable : URL 경로에서 변수 값을 추출할 때 매개변수에 할당하는 기능
    // ex) localhost:8089/board/1 --> 숫자 1을 uid변수에 저장
    @GetMapping("/board/{uid}")
    public String detail(@PathVariable("uid") int uid, Model model){

        // 2.기능 수행 --> uid값을 이용해서 해당 게시글 정보를 조회하는 작업
        //            --> model객체에 Board 저장
        // 실습) 위 내용을 기반으로 기능 구현해보기 ( 메소드명 : view, 입력값 : uid, 반환타입 : Board)
        //       - model 객체에 저장
        //       - boardDetail 페이지로 이동
        Board board = mapper.view(uid);

        System.out.println(board);
        model.addAttribute("board", board);

        return "boardDetail";
    } // datail End

    @GetMapping("/board/updateForm")
    public String updateForm(int uid, Model model){

        Board board = mapper.view(uid);
        model.addAttribute("board", board);

        return"boardUpdate";
    } // updateForm End

    @PostMapping("/board/update")
    public String update(Board board, MultipartFile file){

        // 수정할 때 이미지 저장 폴더 확인 및 생성
        createSaveDirectoryIfNotExists();
        
        // 수정할 때 이미지 파일 처리 로직 개선
        if(file.isEmpty()){
            // 새 파일이 선택되지 않았을 때
            System.out.println("새 파일이 선택되지 않았으므로 기존 이미지 파일명 유지");
            // board 객체의 b_img는 이미 기존값으로 설정되어 있음 (hidden input에서)
        }else{
            // 새 파일이 선택되었을 때
            try {
                // 1.파일 이름이 중복되지 않도록 랜덤값 생성
                String uuid = UUID.randomUUID().toString();
                String originalFilename = file.getOriginalFilename();
                
                // 2.파일 확장자 추출
                String fileExtension = "";
                if(originalFilename != null && originalFilename.contains(".")){
                    fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                
                // 3.고유한 파일명 생성 (UUID + 확장자)
                String uniqueFilename = uuid + fileExtension;
                
                System.out.println("원본 파일명: " + originalFilename);
                System.out.println("저장될 파일명: " + uniqueFilename);
                
                // 4.폴더 경로와 파일 이름을 하나로 병합
                Path filePath = Paths.get(savePath + uniqueFilename);
                
                // 5.해당 경로에 파일 저장
                file.transferTo(filePath);
                
                // 6.Board객체에 새로운 이미지 파일명 저장
                board.setB_img(uniqueFilename);
                
                System.out.println("새 이미지 파일이 성공적으로 저장되었습니다: " + uniqueFilename);

            }catch (Exception e){
                System.out.println("파일 저장 중 오류 발생:");
                e.printStackTrace();
            }
        }

        // 7.데이터베이스에 게시글 정보 업데이트
        mapper.update(board);

        return "redirect:/";
    }

}
