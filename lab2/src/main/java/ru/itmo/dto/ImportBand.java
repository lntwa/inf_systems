package ru.itmo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ru.itmo.entity.*;
import java.time.LocalDateTime;

public record ImportBand(
        @NotBlank String name,
        @Valid @NotNull CoordinatesRequest coordinates,
        @NotNull MusicGenre genre,
        @Positive Long numberOfParticipants,
        @NotNull @Positive Integer singlesCount,
        @NotNull String description,
        @Valid AlbumRequest bestAlbum,
        @NotNull @Positive Integer albumsCount,
        @Valid @NotNull FrontMan frontMan
) {
    public record FrontMan(@NotBlank String name, Color eyeColor, Color hairColor,
                           @Valid LocationRequest location, LocalDateTime birthday, Country nationality) {}
}
