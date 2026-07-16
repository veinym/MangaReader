//package controller;
//
//import entity.manga.Manga;
//import lombok.AllArgsConstructor;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//import service.MangaService;
//
//import java.util.List;
//
//@RequiredArgsConstructor
//@RequestMapping("/api/mangas")
//@RestController
//@Slf4j
//public class MangaController {
//    @Autowired
//    private final MangaService mangaService;
//
//    @GetMapping("/")
//    public ResponseEntity<List<Manga>> getAllMangas() {
//        List<Manga> list = mangaService.getAllMangas();
//        return ResponseEntity.ok(list);
//    }
//}
