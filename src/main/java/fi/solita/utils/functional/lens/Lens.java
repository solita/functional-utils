package fi.solita.utils.functional.lens;

import fi.solita.utils.functional.*;
import fi.solita.utils.functional.Tuple.*;

import java.util.*;
import java.util.function.BiFunction;

import static fi.solita.utils.functional.Collections.*;
import static fi.solita.utils.functional.Functional.flatMap;
import static fi.solita.utils.functional.Functional.map;
import static fi.solita.utils.functional.Functional.head;
import static fi.solita.utils.functional.Functional.reduce;

/**
 * Purely functional getter and setter. 
 */
public final class Lens<T,F> extends Setter<T,F> implements java.util.function.Function<T,F> {
    public final java.util.function.Function<? super T, F> getter;
    
    private Lens(java.util.function.Function<? super T, F> getter, BiFunction<T,java.util.function.Function<F,F>,T> setter) {
        super(setter);
        this.getter = getter;
    }

    /**
     * @return a lens targetting member {@code getter} using {@code builder}.
     */
    public static final <T,F> Lens<T,F> of(final java.util.function.Function<? super T, F> getter, final Builder<T> builder) {
        return new Lens<T,F>(getter, new BiFunction<T,java.util.function.Function<F,F>,T>() {
            @Override
            public T apply(T t1, java.util.function.Function<F, F> t2) {
                return builder.init(t1)
                        .with(getter, t2.apply(getter.apply(t1)))
                        .build();
            }
        });
    }
    
    /**
     * @return a lens targetting member {@code getter} using {@code setter}.
     */
    public static final <T,F> Lens<T,F> of(java.util.function.Function<? super T, F> getter, final BiFunction<T, java.util.function.Function<F,F>, T> setter) {
        return new Lens<T,F>(getter, new BiFunction<T,java.util.function.Function<F,F>,T>() {
            @Override
            public T apply(T t1, java.util.function.Function<F, F> t2) {
                return setter.apply(t1, t2);
            }
        });
    }
    
    public static final <D,E,S> Lens<D,Optional<S>> each(final Lens<D,Optional<E>> lens, final Lens<E,Optional<S>> lens2) {
        return new Lens<D,Optional<S>>(
            new java.util.function.Function<D, Optional<S>>() {
                @Override
                public Optional<S> apply(D t) {
                    return t == null ? null : lens.apply(t).flatMap(lens2);
                }
            },
            new BiFunction<D, java.util.function.Function<Optional<S>,Optional<S>>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<Optional<S>, Optional<S>> f) {
                    return lens.modify(d, new java.util.function.Function<Optional<E>,Optional<E>>() {
                        public Optional<E> apply(Optional<E> c) {
                            return c == null ? null : !c.isPresent() ? c : Optional.of(lens2.modify(c.get(), f));
                        };
                    });
                }
            }
        );
    }
    
    public static final <D,E,S> Lens<D,Optional<S>> eachOptional(final Lens<D,Optional<E>> lens, final Lens<E,S> lens2) {
        return new Lens<D,Optional<S>>(
            new java.util.function.Function<D, Optional<S>>() {
                @Override
                public Optional<S> apply(D t) {
                    return t == null ? null : lens.apply(t).map(lens2);
                }
            },
            new BiFunction<D, java.util.function.Function<Optional<S>,Optional<S>>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<Optional<S>, Optional<S>> f) {
                    return lens.modify(d, new java.util.function.Function<Optional<E>,Optional<E>>() {
                        public Optional<E> apply(Optional<E> c) {
                            return c == null ? null : !c.isPresent() ? c : Optional.of(lens2.modify(c.get(), new java.util.function.Function<S, S>() {
                                @SuppressWarnings("unchecked")
                                @Override
                                public S apply(S t) {
                                    if (t == null) {
                                        return null;
                                    }
                                    Object ret = f.apply(Optional.of(t));
                                    return ret instanceof Optional ? ((Optional<S>)ret).get() : (S)ret;
                                }
                            }));
                        };
                    });
                }
            }
        );
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachCollection(final Lens<D,Collection<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(lens, lens2, new java.util.function.Function<Iterable<E>, Collection<E>>() {
            public Collection<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachCollection(final Monoid<S> combiner, final Lens<D,Collection<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, Collection<E>>() {
            public Collection<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachCollectionIterable(final Lens<D,Collection<E>> lens, final Lens<E,Iterable<S>> lens2) {
        return eachIterableIterable(lens, lens2, new java.util.function.Function<Iterable<E>, Collection<E>>() {
            public Collection<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachCollectionOption(final Monoid<S> combiner, final Lens<D,Collection<E>> lens, final Lens<E,Optional<S>> lens2) {
        return eachIterableOptional(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, Collection<E>>() {
            public Collection<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the list behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachList(final Lens<D,List<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(lens, lens2, new java.util.function.Function<Iterable<E>, List<E>>() {
            public List<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the list behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachList(final Monoid<S> combiner, final Lens<D,List<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, List<E>>() {
            public List<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the list behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachListIterable(final Lens<D,List<E>> lens, final Lens<E,Iterable<S>> lens2) {
        return eachIterableIterable(lens, lens2, new java.util.function.Function<Iterable<E>, List<E>>() {
            public List<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the list behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachListOptional(final Monoid<S> combiner, final Lens<D,List<E>> lens, final Lens<E,Optional<S>> lens2) {
        return eachIterableOptional(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, List<E>>() {
            public List<E> apply(Iterable<E> t) {
                return newList(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the set behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachSet(final Lens<D,Set<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(lens, lens2, new java.util.function.Function<Iterable<E>, Set<E>>() {
            public Set<E> apply(Iterable<E> t) {
                return newSet(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the set behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachSet(final Monoid<S> combiner, final Lens<D,Set<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, Set<E>>() {
            public Set<E> apply(Iterable<E> t) {
                return newSet(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachSetIterable(final Lens<D,Set<E>> lens, final Lens<E,Iterable<S>> lens2) {
        return eachIterableIterable(lens, lens2, new java.util.function.Function<Iterable<E>, Set<E>>() {
            public Set<E> apply(Iterable<E> t) {
                return newSet(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the set behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachSetOptional(final Monoid<S> combiner, final Lens<D,Set<E>> lens, final Lens<E,Optional<S>> lens2) {
        return eachIterableOptional(combiner, lens, lens2, new java.util.function.Function<Iterable<E>, Set<E>>() {
            public Set<E> apply(Iterable<E> t) {
                return newSet(t);
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the sortedset behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachSortedSet(final Lens<D,SortedSet<E>> lens, final Lens<E,S> lens2) {
        return new Lens<D,Iterable<S>>(new java.util.function.Function<D, Iterable<S>>() {
                @Override
                public Iterable<S> apply(D t) {
                    return map(lens2, lens.apply(t));
                }
            },
            new BiFunction<D, java.util.function.Function<Iterable<S>,Iterable<S>>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<Iterable<S>, Iterable<S>> f) {
                    return lens.modify(d, new java.util.function.Function<SortedSet<E>,SortedSet<E>>() {
                        public SortedSet<E> apply(SortedSet<E> c) {
                            return c == null ? null : newSortedSet(c.comparator(), map(new java.util.function.Function<E,E>() {
                                public E apply(E e) {
                                    return lens2.modify(e, s -> head(f.apply(newList(s))));
                                }
                            }, c));
                        };
                    });
                }
        });
    }
    
    /**
     * @return a lens targetting each member of the sortedset behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachSortedSet(final Monoid<S> combiner, final Lens<D,SortedSet<E>> lens, final Lens<E,S> lens2) {
        return new Lens<D,S>(new java.util.function.Function<D, S>() {
                @Override
                public S apply(D t) {
                    return reduce(combiner, map(lens2, lens.apply(t)));
                }
            },
            new BiFunction<D, java.util.function.Function<S,S>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<S, S> f) {
                    return lens.modify(d, new java.util.function.Function<SortedSet<E>,SortedSet<E>>() {
                        public SortedSet<E> apply(SortedSet<E> c) {
                            return c == null ? null : newSortedSet(c.comparator(), map(new java.util.function.Function<E,E>() {
                                public E apply(E e) {
                                    return lens2.modify(e, f);
                                }
                            }, c));
                        };
                    });
                }
            });
    }
    
    /**
     * @return a lens targetting each member of the collection behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachSortedSetIterable(final Lens<D,SortedSet<E>> lens, final Lens<E,Iterable<S>> lens2) {
        return new Lens<D,Iterable<S>>(new java.util.function.Function<D, Iterable<S>>() {
            @Override
            public Iterable<S> apply(D t) {
                return flatMap(lens2, lens.apply(t));
            }
        },
        new BiFunction<D, java.util.function.Function<Iterable<S>,Iterable<S>>, D>() {
            @Override
            public D apply(D d, final java.util.function.Function<Iterable<S>, Iterable<S>> f) {
                return lens.modify(d, new java.util.function.Function<SortedSet<E>,SortedSet<E>>() {
                    public SortedSet<E> apply(SortedSet<E> c) {
                        return c == null ? null : newSortedSet(c.comparator(), map(new java.util.function.Function<E,E>() {
                            public E apply(E e) {
                                return lens2.modify(e, f);
                            }
                        }, c));
                    };
                });
            }
        });
    }
    
    /**
     * @return a lens targetting each member of the sortedset behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachSortedSetOptional(final Monoid<S> combiner, final Lens<D,SortedSet<E>> lens, final Lens<E,Optional<S>> lens2) {
        return new Lens<D,S>(new java.util.function.Function<D, S>() {
                @Override
                public S apply(D t) {
                    return reduce(combiner, flatMap(x -> it(lens2.apply(x)), lens.apply(t)));
                }
            },
            new BiFunction<D, java.util.function.Function<S,S>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<S, S> f) {
                    return lens.modify(d, new java.util.function.Function<SortedSet<E>,SortedSet<E>>() {
                        public SortedSet<E> apply(SortedSet<E> c) {
                            return c == null ? null : newSortedSet(c.comparator(), map(new java.util.function.Function<E,E>() {
                                public E apply(E e) {
                                    return lens2.modify(e, x -> x.map(f));
                                }
                            }, c));
                        };
                    });
                }
            });
    }
    
    /**
     * @return a lens targetting each member of the iterable behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,Iterable<S>> eachIterableIterable(final Lens<D,Iterable<E>> lens, final Lens<E,Iterable<S>> lens2) {
        return eachIterableIterable(lens, lens2, Function.<Iterable<E>>id());
    }
    
    /**
     * @return a lens targetting each member of the iterable behind {@code lens}.
     */
    public static final <D,E,S> Lens<D,S> eachIterable(Monoid<S> combiner, final Lens<D,Iterable<E>> lens, final Lens<E,S> lens2) {
        return eachIterable(combiner, lens, lens2, Function.<Iterable<E>>id());
    }
    
    private static final <D,E,S,C extends Iterable<E>> Lens<D,Iterable<S>> eachIterable(final Lens<D,C> lens, final Lens<E,S> lens2, final java.util.function.Function<Iterable<E>,C> wrap) {
        return new Lens<D,Iterable<S>>(new java.util.function.Function<D, Iterable<S>>() {
            @Override
            public Iterable<S> apply(D t) {
                return map(lens2, lens.apply(t));
            }
        },
        new BiFunction<D, java.util.function.Function<Iterable<S>,Iterable<S>>, D>() {
            @Override
            public D apply(D d, final java.util.function.Function<Iterable<S>, Iterable<S>> f) {
                return lens.modify(d, new java.util.function.Function<C,C>() {
                    public C apply(C c) {
                        return wrap.apply(map(new java.util.function.Function<E,E>() {
                            public E apply(E e) {
                                return lens2.modify(e, s -> head(f.apply(newList(s))));
                            }
                        }, c));
                    };
                });
            }
        });
    }
    
    private static final <D,E,S,C extends Iterable<E>> Lens<D,S> eachIterable(final Monoid<S> combiner, final Lens<D,C> lens, final Lens<E,S> lens2, final java.util.function.Function<Iterable<E>,C> wrap) {
        return new Lens<D,S>(new java.util.function.Function<D, S>() {
                @Override
                public S apply(D t) {
                    return reduce(combiner, map(lens2, lens.apply(t)));
                }
            },
            new BiFunction<D, java.util.function.Function<S,S>, D>() {
                @Override
                public D apply(D d, final java.util.function.Function<S, S> f) {
                    return lens.modify(d, new java.util.function.Function<C,C>() {
                        public C apply(C c) {
                            return wrap.apply(map(new java.util.function.Function<E,E>() {
                                public E apply(E e) {
                                    return lens2.modify(e, f);
                                }
                            }, c));
                        };
                    });
                }
            });
    }
    
    private static final <D,E,S,C extends Iterable<E>> Lens<D,S> eachIterableOptional(final Monoid<S> combiner, final Lens<D,C> lens, final Lens<E,Optional<S>> lens2, final java.util.function.Function<Iterable<E>,C> wrap) {
        return new Lens<D,S>(new java.util.function.Function<D, S>() {
            @Override
            public S apply(D t) {
                return reduce(combiner, flatMap(x -> it(lens2.apply(x)), lens.apply(t)));
            }
        },
        new BiFunction<D, java.util.function.Function<S,S>, D>() {
            @Override
            public D apply(D d, final java.util.function.Function<S, S> f) {
                return lens.modify(d, new java.util.function.Function<C,C>() {
                    public C apply(C c) {
                        return wrap.apply(map(new java.util.function.Function<E,E>() {
                            public E apply(E e) {
                                return lens2.modify(e, x -> x.map(f));
                            }
                        }, c));
                    };
                });
            }
        });
    }
    
    private static final <D,E,S,C extends Iterable<E>> Lens<D,Iterable<S>> eachIterableIterable(final Lens<D,C> lens, final Lens<E,Iterable<S>> lens2, final java.util.function.Function<Iterable<E>,C> wrap) {
        return new Lens<D,Iterable<S>>(new java.util.function.Function<D, Iterable<S>>() {
            @Override
            public Iterable<S> apply(D t) {
                return flatMap(lens2, lens.apply(t));
            }
        },
        new BiFunction<D, java.util.function.Function<Iterable<S>,Iterable<S>>, D>() {
            @Override
            public D apply(D d, final java.util.function.Function<Iterable<S>, Iterable<S>> f) {
                return lens.modify(d, new java.util.function.Function<C,C>() {
                    public C apply(C c) {
                        return wrap.apply(map(new java.util.function.Function<E,E>() {
                            public E apply(E e) {
                                return lens2.modify(e, f);
                            }
                        }, c));
                    };
                });
            }
        });
    }
    
    public static final <K,V> Lens<Map<K,V>,V> mapValue(final K key) {
        return new Lens<Map<K,V>, V>(new java.util.function.Function<Map<K,V>, V>() {
            public V apply(Map<K, V> t) {
                return t.get(key);
            }
        }, new BiFunction<Map<K,V>, java.util.function.Function<V,V>, Map<K,V>>() {
            @Override
            public Map<K, V> apply(Map<K, V> m, java.util.function.Function<V, V> f) {
                return m.containsKey(key) ? FunctionalM.with(SemiGroups.<V>last(), key, f.apply(m.get(key)), m) : m;
            }
        });
    }
    
    /**
     * @see #get
     */
    public F apply(T t) {
        return get(t);
    }

    /**
     * @return the value this lens is targetting in {@code t}.
     */
    public final F get(T t) {
        return t == null ? null : getter.apply(t);
    }
    
    @Override
    public String toString() {
        return "(" + getter.toString() + "," + super.toString() + ")";
    }

    /**
     * @return composition of this and {@code otherLens}.
     */
    public final <O> Lens<T,O> andThen(final Lens<F,O> otherLens) {
        return new Lens<T,O>(new java.util.function.Function<T,O>() {
            public O apply(T t) {
                return otherLens.get(get(t));
            }
        }, new BiFunction<T,java.util.function.Function<O,O>,T>() {
            public T apply(T tt, final java.util.function.Function<O,O> fo) {
                return modify(tt, new java.util.function.Function<F,F>() {
                    public F apply(F f) {
                        return otherLens.modify(f, fo);
                    }
                });
            }
        });
    }
    
    /**
     * @return identity lens.
     */
    public static final <T> Lens<T,T> id() {
        return Lens.of(Function.<T>id(), new BiFunction<T, java.util.function.Function<T,T>, T>() {
            public T apply(T t1, java.util.function.Function<T, T> t2) {
                return t2.apply(t1);
            }
        });
    }
    
    /**
     * @return lens targetting left side of an Either.
     */
    public static final <L,R> Lens<Either<L,R>,Optional<L>> left() {
        return new Lens<Either<L,R>, Optional<L>>(new java.util.function.Function<Either<L,R>, Optional<L>>() {
            public Optional<L> apply(Either<L, R> t) {
                return t.left;
            }
        }, new BiFunction<Either<L,R>, java.util.function.Function<Optional<L>,Optional<L>>, Either<L,R>>() {
            @Override
            public Either<L, R> apply(Either<L, R> t, final java.util.function.Function<Optional<L>, Optional<L>> f) {
                return t.first(new java.util.function.Function<L, L>() {
                    public L apply(L t) {
                        return f.apply(Optional.of(t)).get();
                    }
                });
            }
        });
    }
    
    /**
     * @return lens targetting right side of an Either.
     */
    public static final <L,R> Lens<Either<L,R>,Optional<R>> right() {
        return new Lens<Either<L,R>, Optional<R>>(new java.util.function.Function<Either<L,R>, Optional<R>>() {
            public Optional<R> apply(Either<L, R> t) {
                return t.right;
            }
        }, new BiFunction<Either<L,R>, java.util.function.Function<Optional<R>,Optional<R>>, Either<L,R>>() {
            @Override
            public Either<L, R> apply(Either<L, R> t, final java.util.function.Function<Optional<R>, Optional<R>> f) {
                return t.second(new java.util.function.Function<R, R>() {
                    public R apply(R t) {
                        return f.apply(Optional.of(t)).get();
                    }
                });
            }
        });
    }
    
    public static final <T,O> Lens<Pair<T,O>,T> pairLeft() {
        return new Lens<Pair<T,O>, T>(new java.util.function.Function<Pair<T,O>, T>() {
            public T apply(Pair<T,O> t) {
                return t.left();
            }
        }, new BiFunction<Pair<T,O>, java.util.function.Function<T,T>, Pair<T,O>>() {
            @Override
            public Pair<T,O> apply(Pair<T,O> t, java.util.function.Function<T, T> f) {
                return t.first(f);
            }
        });
    }
    
    public static final <T,O> Lens<Pair<O,T>,T> pairRight() {
        return new Lens<Pair<O,T>, T>(new java.util.function.Function<Pair<O,T>, T>() {
            public T apply(Pair<O,T> t) {
                return t.right();
            }
        }, new BiFunction<Pair<O,T>, java.util.function.Function<T,T>, Pair<O,T>>() {
            @Override
            public Pair<O,T> apply(Pair<O,T> t, java.util.function.Function<T, T> f) {
                return t.second(f);
            }
        });
    }
    
    /**
     * @return lens targetting field 1 of a tuple.
     */
    public static final <T> Lens<_1<T>,T> _1() {
        return new Lens<_1<T>, T>(new java.util.function.Function<_1<T>, T>() {
            public T apply(_1<T> t) {
                return t.get_1();
            }
        }, new BiFunction<_1<T>, java.util.function.Function<T,T>, _1<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _1<T> apply(_1<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[0] = f.apply(t.get_1());
                return (_1<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 2 of a tuple.
     */
    public static final <T> Lens<_2<T>,T> _2() {
        return new Lens<_2<T>, T>(new java.util.function.Function<_2<T>, T>() {
            public T apply(_2<T> t) {
                return t.get_2();
            }
        }, new BiFunction<_2<T>, java.util.function.Function<T,T>, _2<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _2<T> apply(_2<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[1] = f.apply(t.get_2());
                return (_2<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 3 of a tuple.
     */
    public static final <T> Lens<_3<T>,T> _3() {
        return new Lens<_3<T>, T>(new java.util.function.Function<_3<T>, T>() {
            public T apply(_3<T> t) {
                return t.get_3();
            }
        }, new BiFunction<_3<T>, java.util.function.Function<T,T>, _3<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _3<T> apply(_3<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[2] = f.apply(t.get_3());
                return (_3<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 4 of a tuple.
     */
    public static final <T> Lens<_4<T>,T> _4() {
        return new Lens<_4<T>, T>(new java.util.function.Function<_4<T>, T>() {
            public T apply(_4<T> t) {
                return t.get_4();
            }
        }, new BiFunction<_4<T>, java.util.function.Function<T,T>, _4<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _4<T> apply(_4<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[3] = f.apply(t.get_4());
                return (_4<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 5 of a tuple.
     */
    public static final <T> Lens<_5<T>,T> _5() {
        return new Lens<_5<T>, T>(new java.util.function.Function<_5<T>, T>() {
            public T apply(_5<T> t) {
                return t.get_5();
            }
        }, new BiFunction<_5<T>, java.util.function.Function<T,T>, _5<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _5<T> apply(_5<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[4] = f.apply(t.get_5());
                return (_5<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 6 of a tuple.
     */
    public static final <T> Lens<_6<T>,T> _6() {
        return new Lens<_6<T>, T>(new java.util.function.Function<_6<T>, T>() {
            public T apply(_6<T> t) {
                return t.get_6();
            }
        }, new BiFunction<_6<T>, java.util.function.Function<T,T>, _6<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _6<T> apply(_6<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[5] = f.apply(t.get_6());
                return (_6<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 7 of a tuple.
     */
    public static final <T> Lens<_7<T>,T> _7() {
        return new Lens<_7<T>, T>(new java.util.function.Function<_7<T>, T>() {
            public T apply(_7<T> t) {
                return t.get_7();
            }
        }, new BiFunction<_7<T>, java.util.function.Function<T,T>, _7<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _7<T> apply(_7<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[6] = f.apply(t.get_7());
                return (_7<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 8 of a tuple.
     */
    public static final <T> Lens<_8<T>,T> _8() {
        return new Lens<_8<T>, T>(new java.util.function.Function<_8<T>, T>() {
            public T apply(_8<T> t) {
                return t.get_8();
            }
        }, new BiFunction<_8<T>, java.util.function.Function<T,T>, _8<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _8<T> apply(_8<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[7] = f.apply(t.get_8());
                return (_8<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 9 of a tuple.
     */
    public static final <T> Lens<_9<T>,T> _9() {
        return new Lens<_9<T>, T>(new java.util.function.Function<_9<T>, T>() {
            public T apply(_9<T> t) {
                return t.get_9();
            }
        }, new BiFunction<_9<T>, java.util.function.Function<T,T>, _9<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _9<T> apply(_9<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[8] = f.apply(t.get_9());
                return (_9<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 10 of a tuple.
     */
    public static final <T> Lens<_10<T>,T> _10() {
        return new Lens<_10<T>, T>(new java.util.function.Function<_10<T>, T>() {
            public T apply(_10<T> t) {
                return t.get_10();
            }
        }, new BiFunction<_10<T>, java.util.function.Function<T,T>, _10<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _10<T> apply(_10<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[9] = f.apply(t.get_10());
                return (_10<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 11 of a tuple.
     */
    public static final <T> Lens<_11<T>,T> _11() {
        return new Lens<_11<T>, T>(new java.util.function.Function<_11<T>, T>() {
            public T apply(_11<T> t) {
                return t.get_11();
            }
        }, new BiFunction<_11<T>, java.util.function.Function<T,T>, _11<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _11<T> apply(_11<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[10] = f.apply(t.get_11());
                return (_11<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 12 of a tuple.
     */
    public static final <T> Lens<_12<T>,T> _12() {
        return new Lens<_12<T>, T>(new java.util.function.Function<_12<T>, T>() {
            public T apply(_12<T> t) {
                return t.get_12();
            }
        }, new BiFunction<_12<T>, java.util.function.Function<T,T>, _12<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _12<T> apply(_12<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[11] = f.apply(t.get_12());
                return (_12<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 13 of a tuple.
     */
    public static final <T> Lens<_13<T>,T> _13() {
        return new Lens<_13<T>, T>(new java.util.function.Function<_13<T>, T>() {
            public T apply(_13<T> t) {
                return t.get_13();
            }
        }, new BiFunction<_13<T>, java.util.function.Function<T,T>, _13<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _13<T> apply(_13<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[12] = f.apply(t.get_13());
                return (_13<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 14 of a tuple.
     */
    public static final <T> Lens<_14<T>,T> _14() {
        return new Lens<_14<T>, T>(new java.util.function.Function<_14<T>, T>() {
            public T apply(_14<T> t) {
                return t.get_14();
            }
        }, new BiFunction<_14<T>, java.util.function.Function<T,T>, _14<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _14<T> apply(_14<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[13] = f.apply(t.get_14());
                return (_14<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 15 of a tuple.
     */
    public static final <T> Lens<_15<T>,T> _15() {
        return new Lens<_15<T>, T>(new java.util.function.Function<_15<T>, T>() {
            public T apply(_15<T> t) {
                return t.get_15();
            }
        }, new BiFunction<_15<T>, java.util.function.Function<T,T>, _15<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _15<T> apply(_15<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[14] = f.apply(t.get_15());
                return (_15<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 16 of a tuple.
     */
    public static final <T> Lens<_16<T>,T> _16() {
        return new Lens<_16<T>, T>(new java.util.function.Function<_16<T>, T>() {
            public T apply(_16<T> t) {
                return t.get_16();
            }
        }, new BiFunction<_16<T>, java.util.function.Function<T,T>, _16<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _16<T> apply(_16<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[15] = f.apply(t.get_16());
                return (_16<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 17 of a tuple.
     */
    public static final <T> Lens<_17<T>,T> _17() {
        return new Lens<_17<T>, T>(new java.util.function.Function<_17<T>, T>() {
            public T apply(_17<T> t) {
                return t.get_17();
            }
        }, new BiFunction<_17<T>, java.util.function.Function<T,T>, _17<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _17<T> apply(_17<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[16] = f.apply(t.get_17());
                return (_17<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 18 of a tuple.
     */
    public static final <T> Lens<_18<T>,T> _18() {
        return new Lens<_18<T>, T>(new java.util.function.Function<_18<T>, T>() {
            public T apply(_18<T> t) {
                return t.get_18();
            }
        }, new BiFunction<_18<T>, java.util.function.Function<T,T>, _18<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _18<T> apply(_18<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[17] = f.apply(t.get_18());
                return (_18<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 19 of a tuple.
     */
    public static final <T> Lens<_19<T>,T> _19() {
        return new Lens<_19<T>, T>(new java.util.function.Function<_19<T>, T>() {
            public T apply(_19<T> t) {
                return t.get_19();
            }
        }, new BiFunction<_19<T>, java.util.function.Function<T,T>, _19<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _19<T> apply(_19<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[18] = f.apply(t.get_19());
                return (_19<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 20 of a tuple.
     */
    public static final <T> Lens<_20<T>,T> _20() {
        return new Lens<_20<T>, T>(new java.util.function.Function<_20<T>, T>() {
            public T apply(_20<T> t) {
                return t.get_20();
            }
        }, new BiFunction<_20<T>, java.util.function.Function<T,T>, _20<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _20<T> apply(_20<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[19] = f.apply(t.get_20());
                return (_20<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 21 of a tuple.
     */
    public static final <T> Lens<_21<T>,T> _21() {
        return new Lens<_21<T>, T>(new java.util.function.Function<_21<T>, T>() {
            public T apply(_21<T> t) {
                return t.get_21();
            }
        }, new BiFunction<_21<T>, java.util.function.Function<T,T>, _21<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _21<T> apply(_21<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[20] = f.apply(t.get_21());
                return (_21<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 22 of a tuple.
     */
    public static final <T> Lens<_22<T>,T> _22() {
        return new Lens<_22<T>, T>(new java.util.function.Function<_22<T>, T>() {
            public T apply(_22<T> t) {
                return t.get_22();
            }
        }, new BiFunction<_22<T>, java.util.function.Function<T,T>, _22<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _22<T> apply(_22<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[21] = f.apply(t.get_22());
                return (_22<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 23 of a tuple.
     */
    public static final <T> Lens<_23<T>,T> _23() {
        return new Lens<_23<T>, T>(new java.util.function.Function<_23<T>, T>() {
            public T apply(_23<T> t) {
                return t.get_23();
            }
        }, new BiFunction<_23<T>, java.util.function.Function<T,T>, _23<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _23<T> apply(_23<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[22] = f.apply(t.get_23());
                return (_23<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 24 of a tuple.
     */
    public static final <T> Lens<_24<T>,T> _24() {
        return new Lens<_24<T>, T>(new java.util.function.Function<_24<T>, T>() {
            public T apply(_24<T> t) {
                return t.get_24();
            }
        }, new BiFunction<_24<T>, java.util.function.Function<T,T>, _24<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _24<T> apply(_24<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[23] = f.apply(t.get_24());
                return (_24<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 25 of a tuple.
     */
    public static final <T> Lens<_25<T>,T> _25() {
        return new Lens<_25<T>, T>(new java.util.function.Function<_25<T>, T>() {
            public T apply(_25<T> t) {
                return t.get_25();
            }
        }, new BiFunction<_25<T>, java.util.function.Function<T,T>, _25<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _25<T> apply(_25<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[24] = f.apply(t.get_25());
                return (_25<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 26 of a tuple.
     */
    public static final <T> Lens<_26<T>,T> _26() {
        return new Lens<_26<T>, T>(new java.util.function.Function<_26<T>, T>() {
            public T apply(_26<T> t) {
                return t.get_26();
            }
        }, new BiFunction<_26<T>, java.util.function.Function<T,T>, _26<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _26<T> apply(_26<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[25] = f.apply(t.get_26());
                return (_26<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 27 of a tuple.
     */
    public static final <T> Lens<_27<T>,T> _27() {
        return new Lens<_27<T>, T>(new java.util.function.Function<_27<T>, T>() {
            public T apply(_27<T> t) {
                return t.get_27();
            }
        }, new BiFunction<_27<T>, java.util.function.Function<T,T>, _27<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _27<T> apply(_27<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[26] = f.apply(t.get_27());
                return (_27<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 28 of a tuple.
     */
    public static final <T> Lens<_28<T>,T> _28() {
        return new Lens<_28<T>, T>(new java.util.function.Function<_28<T>, T>() {
            public T apply(_28<T> t) {
                return t.get_28();
            }
        }, new BiFunction<_28<T>, java.util.function.Function<T,T>, _28<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _28<T> apply(_28<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[27] = f.apply(t.get_28());
                return (_28<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 29 of a tuple.
     */
    public static final <T> Lens<_29<T>,T> _29() {
        return new Lens<_29<T>, T>(new java.util.function.Function<_29<T>, T>() {
            public T apply(_29<T> t) {
                return t.get_29();
            }
        }, new BiFunction<_29<T>, java.util.function.Function<T,T>, _29<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _29<T> apply(_29<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[28] = f.apply(t.get_29());
                return (_29<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 30 of a tuple.
     */
    public static final <T> Lens<_30<T>,T> _30() {
        return new Lens<_30<T>, T>(new java.util.function.Function<_30<T>, T>() {
            public T apply(_30<T> t) {
                return t.get_30();
            }
        }, new BiFunction<_30<T>, java.util.function.Function<T,T>, _30<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _30<T> apply(_30<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[29] = f.apply(t.get_30());
                return (_30<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 31 of a tuple.
     */
    public static final <T> Lens<_31<T>,T> _31() {
        return new Lens<_31<T>, T>(new java.util.function.Function<_31<T>, T>() {
            public T apply(_31<T> t) {
                return t.get_31();
            }
        }, new BiFunction<_31<T>, java.util.function.Function<T,T>, _31<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _31<T> apply(_31<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[30] = f.apply(t.get_31());
                return (_31<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 32 of a tuple.
     */
    public static final <T> Lens<_32<T>,T> _32() {
        return new Lens<_32<T>, T>(new java.util.function.Function<_32<T>, T>() {
            public T apply(_32<T> t) {
                return t.get_32();
            }
        }, new BiFunction<_32<T>, java.util.function.Function<T,T>, _32<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _32<T> apply(_32<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[31] = f.apply(t.get_32());
                return (_32<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 33 of a tuple.
     */
    public static final <T> Lens<_33<T>,T> _33() {
        return new Lens<_33<T>, T>(new java.util.function.Function<_33<T>, T>() {
            public T apply(_33<T> t) {
                return t.get_33();
            }
        }, new BiFunction<_33<T>, java.util.function.Function<T,T>, _33<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _33<T> apply(_33<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[32] = f.apply(t.get_33());
                return (_33<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 34 of a tuple.
     */
    public static final <T> Lens<_34<T>,T> _34() {
        return new Lens<_34<T>, T>(new java.util.function.Function<_34<T>, T>() {
            public T apply(_34<T> t) {
                return t.get_34();
            }
        }, new BiFunction<_34<T>, java.util.function.Function<T,T>, _34<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _34<T> apply(_34<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[33] = f.apply(t.get_34());
                return (_34<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 35 of a tuple.
     */
    public static final <T> Lens<_35<T>,T> _35() {
        return new Lens<_35<T>, T>(new java.util.function.Function<_35<T>, T>() {
            public T apply(_35<T> t) {
                return t.get_35();
            }
        }, new BiFunction<_35<T>, java.util.function.Function<T,T>, _35<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _35<T> apply(_35<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[34] = f.apply(t.get_35());
                return (_35<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 36 of a tuple.
     */
    public static final <T> Lens<_36<T>,T> _36() {
        return new Lens<_36<T>, T>(new java.util.function.Function<_36<T>, T>() {
            public T apply(_36<T> t) {
                return t.get_36();
            }
        }, new BiFunction<_36<T>, java.util.function.Function<T,T>, _36<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _36<T> apply(_36<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[35] = f.apply(t.get_36());
                return (_36<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 37 of a tuple.
     */
    public static final <T> Lens<_37<T>,T> _37() {
        return new Lens<_37<T>, T>(new java.util.function.Function<_37<T>, T>() {
            public T apply(_37<T> t) {
                return t.get_37();
            }
        }, new BiFunction<_37<T>, java.util.function.Function<T,T>, _37<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _37<T> apply(_37<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[36] = f.apply(t.get_37());
                return (_37<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 38 of a tuple.
     */
    public static final <T> Lens<_38<T>,T> _38() {
        return new Lens<_38<T>, T>(new java.util.function.Function<_38<T>, T>() {
            public T apply(_38<T> t) {
                return t.get_38();
            }
        }, new BiFunction<_38<T>, java.util.function.Function<T,T>, _38<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _38<T> apply(_38<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[37] = f.apply(t.get_38());
                return (_38<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 39 of a tuple.
     */
    public static final <T> Lens<_39<T>,T> _39() {
        return new Lens<_39<T>, T>(new java.util.function.Function<_39<T>, T>() {
            public T apply(_39<T> t) {
                return t.get_39();
            }
        }, new BiFunction<_39<T>, java.util.function.Function<T,T>, _39<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _39<T> apply(_39<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[38] = f.apply(t.get_39());
                return (_39<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 40 of a tuple.
     */
    public static final <T> Lens<_40<T>,T> _40() {
        return new Lens<_40<T>, T>(new java.util.function.Function<_40<T>, T>() {
            public T apply(_40<T> t) {
                return t.get_40();
            }
        }, new BiFunction<_40<T>, java.util.function.Function<T,T>, _40<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _40<T> apply(_40<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[39] = f.apply(t.get_40());
                return (_40<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 41 of a tuple.
     */
    public static final <T> Lens<_41<T>,T> _41() {
        return new Lens<_41<T>, T>(new java.util.function.Function<_41<T>, T>() {
            public T apply(_41<T> t) {
                return t.get_41();
            }
        }, new BiFunction<_41<T>, java.util.function.Function<T,T>, _41<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _41<T> apply(_41<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[40] = f.apply(t.get_41());
                return (_41<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 42 of a tuple.
     */
    public static final <T> Lens<_42<T>,T> _42() {
        return new Lens<_42<T>, T>(new java.util.function.Function<_42<T>, T>() {
            public T apply(_42<T> t) {
                return t.get_42();
            }
        }, new BiFunction<_42<T>, java.util.function.Function<T,T>, _42<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _42<T> apply(_42<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[41] = f.apply(t.get_42());
                return (_42<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 43 of a tuple.
     */
    public static final <T> Lens<_43<T>,T> _43() {
        return new Lens<_43<T>, T>(new java.util.function.Function<_43<T>, T>() {
            public T apply(_43<T> t) {
                return t.get_43();
            }
        }, new BiFunction<_43<T>, java.util.function.Function<T,T>, _43<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _43<T> apply(_43<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[42] = f.apply(t.get_43());
                return (_43<T>) Tuple.of(vs);
            }
        });
    }
    
    /**
     * @return lens targetting field 44 of a tuple.
     */
    public static final <T> Lens<_44<T>,T> _44() {
        return new Lens<_44<T>, T>(new java.util.function.Function<_44<T>, T>() {
            public T apply(_44<T> t) {
                return t.get_44();
            }
        }, new BiFunction<_44<T>, java.util.function.Function<T,T>, _44<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _44<T> apply(_44<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[43] = f.apply(t.get_44());
                return (_44<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 45 of a tuple.
     */
    public static final <T> Lens<_45<T>,T> _45() {
        return new Lens<_45<T>, T>(new java.util.function.Function<_45<T>, T>() {
            public T apply(_45<T> t) {
                return t.get_45();
            }
        }, new BiFunction<_45<T>, java.util.function.Function<T,T>, _45<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _45<T> apply(_45<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[44] = f.apply(t.get_45());
                return (_45<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 46 of a tuple.
     */
    public static final <T> Lens<_46<T>,T> _46() {
        return new Lens<_46<T>, T>(new java.util.function.Function<_46<T>, T>() {
            public T apply(_46<T> t) {
                return t.get_46();
            }
        }, new BiFunction<_46<T>, java.util.function.Function<T,T>, _46<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _46<T> apply(_46<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[45] = f.apply(t.get_46());
                return (_46<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 47 of a tuple.
     */
    public static final <T> Lens<_47<T>,T> _47() {
        return new Lens<_47<T>, T>(new java.util.function.Function<_47<T>, T>() {
            public T apply(_47<T> t) {
                return t.get_47();
            }
        }, new BiFunction<_47<T>, java.util.function.Function<T,T>, _47<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _47<T> apply(_47<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[46] = f.apply(t.get_47());
                return (_47<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 48 of a tuple.
     */
    public static final <T> Lens<_48<T>,T> _48() {
        return new Lens<_48<T>, T>(new java.util.function.Function<_48<T>, T>() {
            public T apply(_48<T> t) {
                return t.get_48();
            }
        }, new BiFunction<_48<T>, java.util.function.Function<T,T>, _48<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _48<T> apply(_48<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[47] = f.apply(t.get_48());
                return (_48<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 49 of a tuple.
     */
    public static final <T> Lens<_49<T>,T> _49() {
        return new Lens<_49<T>, T>(new java.util.function.Function<_49<T>, T>() {
            public T apply(_49<T> t) {
                return t.get_49();
            }
        }, new BiFunction<_49<T>, java.util.function.Function<T,T>, _49<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _49<T> apply(_49<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[48] = f.apply(t.get_49());
                return (_49<T>) Tuple.of(vs);
            }
        });
    }

    /**
     * @return lens targetting field 50 of a tuple.
     */
    public static final <T> Lens<_50<T>,T> _50() {
        return new Lens<_50<T>, T>(new java.util.function.Function<_50<T>, T>() {
            public T apply(_50<T> t) {
                return t.get_50();
            }
        }, new BiFunction<_50<T>, java.util.function.Function<T,T>, _50<T>>() {
            @SuppressWarnings("unchecked")
            @Override
            public _50<T> apply(_50<T> t, java.util.function.Function<T, T> f) {
                Object[] vs = ((Tuple)t).toArray();
                vs[49] = f.apply(t.get_50());
                return (_50<T>) Tuple.of(vs);
            }
        });
    }

}
