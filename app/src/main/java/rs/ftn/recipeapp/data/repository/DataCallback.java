package rs.ftn.recipeapp.data.repository;

public interface DataCallback<T> {
    void onSuccess(T data);
    void onError(Exception e);
}