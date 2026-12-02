package Domain;

public abstract class Entity<ID> {
    private ID id;

    public Entity(ID id) {
        this.id = id;
    }

    public Entity() {
    }

    public ID getId() {
        return id;
    }

    public void setId(ID id) {
        this.id = id;
    }
}