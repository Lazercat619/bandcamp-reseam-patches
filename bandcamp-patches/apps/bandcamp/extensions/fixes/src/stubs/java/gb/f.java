package gb;

public interface f {
    interface a {
        void a(b database);
    }

    interface b {
        c b(String sql);
    }

    interface c {
        boolean next();

        String getString(int column);

        void close();
    }

    void b(a query);
}
