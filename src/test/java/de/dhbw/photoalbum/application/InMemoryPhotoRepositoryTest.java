package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.PhotoRepository;

/** Vertrag von {@link PhotoRepository} für den Test-Adapter (ADR-001, ADR-005). */
class InMemoryPhotoRepositoryTest extends PhotoRepositoryContract {

    @Override
    protected PhotoRepository createRepository() {
        return new InMemoryPhotoRepository();
    }
}
