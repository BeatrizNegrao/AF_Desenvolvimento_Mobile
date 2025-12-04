package com.example.af;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface RestCountriesApi {
    @GET("name/{name}?fields=name,capital")
    Call<List<Country>> searchCountryByName(@Path("name") String name);
}